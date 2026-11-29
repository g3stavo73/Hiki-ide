use serde::{Deserialize, Serialize};

use hiki_core::{Error, Result};

use crate::Version;

/// Capability an extension may request.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Permission {
    /// Read project and workspace contents.
    #[serde(rename = "workspace.read")]
    WorkspaceRead,
    /// Modify project and workspace contents.
    #[serde(rename = "workspace.write")]
    WorkspaceWrite,
    /// Start child processes.
    #[serde(rename = "process.spawn")]
    ProcessSpawn,
    /// Access the network.
    #[serde(rename = "network")]
    Network,
}

/// Inclusive range of host API versions an extension supports.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct ApiRange {
    pub min: Version,
    pub max: Version,
}

/// Runtime an extension entry point targets.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum EntryKind {
    /// TypeScript executed by the extension host.
    #[serde(rename = "typescript")]
    TypeScript,
    /// Plain JavaScript executed by the extension host.
    #[serde(rename = "javascript")]
    JavaScript,
    /// WebAssembly module.
    #[serde(rename = "wasm")]
    Wasm,
}

/// Where the extension starts.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct EntryPoint {
    pub kind: EntryKind,
    pub main: String,
}

/// Validated extension manifest.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Manifest {
    pub id: String,
    pub name: String,
    pub version: Version,
    pub publisher: String,
    pub api: ApiRange,
    pub permissions: Vec<Permission>,
    pub entry: EntryPoint,
}

impl Manifest {
    /// Parses and validates a manifest from JSON.
    ///
    /// # Errors
    ///
    /// Returns [`Error::InvalidManifest`] when the JSON is malformed or a field is invalid.
    pub fn parse(json: &str) -> Result<Self> {
        let manifest: Self = serde_json::from_str(json)
            .map_err(|error| Error::InvalidManifest(error.to_string()))?;
        manifest.validate()?;
        Ok(manifest)
    }

    /// Validates invariants that serde cannot express.
    ///
    /// # Errors
    ///
    /// Returns [`Error::InvalidManifest`] when an identifier, name, entry point or version range is
    /// invalid.
    pub fn validate(&self) -> Result<()> {
        validate_id(&self.id)?;
        if self.name.trim().is_empty() {
            return Err(Error::InvalidManifest("name is empty".to_owned()));
        }
        if self.publisher.trim().is_empty() {
            return Err(Error::InvalidManifest("publisher is empty".to_owned()));
        }
        if self.entry.main.trim().is_empty() {
            return Err(Error::InvalidManifest("entry.main is empty".to_owned()));
        }
        if self.entry.main.starts_with('/') || self.entry.main.contains("..") {
            return Err(Error::InvalidManifest(
                "entry.main must be a relative path inside the extension".to_owned(),
            ));
        }
        if self.api.min > self.api.max {
            return Err(Error::InvalidManifest(
                "api.min must not be greater than api.max".to_owned(),
            ));
        }
        Ok(())
    }

    /// Whether this extension supports the given host API version.
    #[must_use]
    pub fn is_compatible_with(&self, host: Version) -> bool {
        host >= self.api.min && host <= self.api.max
    }

    /// Whether the extension declares a permission.
    #[must_use]
    pub fn has_permission(&self, permission: Permission) -> bool {
        self.permissions.contains(&permission)
    }
}

fn validate_id(id: &str) -> Result<()> {
    let parts: Vec<&str> = id.split('.').collect();
    let valid = parts.len() >= 2
        && parts.iter().all(|part| {
            !part.is_empty()
                && part
                    .bytes()
                    .all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b == b'-')
        });
    if valid {
        Ok(())
    } else {
        Err(Error::InvalidManifest(format!(
            "extension id `{id}` must be reverse-DNS, e.g. dev.hiki.hello-world"
        )))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const VALID: &str = r#"{
        "id": "dev.hiki.hello-world",
        "name": "Hello World",
        "version": "0.1.0",
        "publisher": "hiki",
        "api": { "min": "1.0.0", "max": "1.99.0" },
        "permissions": ["workspace.read"],
        "entry": { "kind": "typescript", "main": "dist/index.js" }
    }"#;

    #[test]
    fn parses_valid_manifest() {
        let manifest = Manifest::parse(VALID).unwrap();
        assert_eq!(manifest.id, "dev.hiki.hello-world");
        assert!(manifest.has_permission(Permission::WorkspaceRead));
        assert!(!manifest.has_permission(Permission::Network));
        assert!(manifest.is_compatible_with(Version::new(1, 4, 0)));
        assert!(!manifest.is_compatible_with(Version::new(2, 0, 0)));
    }

    #[test]
    fn rejects_unknown_permission() {
        let json = VALID.replace("\"workspace.read\"", "\"root.everything\"");
        let error = Manifest::parse(&json).unwrap_err();
        assert!(matches!(error, Error::InvalidManifest(_)));
    }

    #[test]
    fn rejects_unknown_fields() {
        let json = VALID.replace(
            "\"publisher\": \"hiki\",",
            "\"publisher\": \"hiki\", \"evil\": true,",
        );
        assert!(Manifest::parse(&json).is_err());
    }

    #[test]
    fn rejects_invalid_ids() {
        for id in ["hello", "Dev.Hiki", "dev..hiki", ".dev.hiki"] {
            let json = VALID.replace("dev.hiki.hello-world", id);
            assert!(Manifest::parse(&json).is_err(), "should reject {id:?}");
        }
    }

    #[test]
    fn rejects_inverted_range() {
        let json = VALID.replace("\"min\": \"1.0.0\"", "\"min\": \"2.0.0\"");
        assert!(Manifest::parse(&json).is_err());
    }

    #[test]
    fn rejects_escaping_entry_point() {
        for main in ["../evil.js", "/usr/bin/evil"] {
            let json = VALID.replace("dist/index.js", main);
            assert!(Manifest::parse(&json).is_err(), "should reject {main:?}");
        }
    }
}
