use std::collections::BTreeMap;

use hiki_core::{Error, Result};

use crate::{Manifest, Permission, Version};

/// An installed extension.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct InstalledExtension {
    pub manifest: Manifest,
    pub enabled: bool,
}

impl InstalledExtension {
    /// Permissions granted to this extension.
    #[must_use]
    pub fn permissions(&self) -> &[Permission] {
        &self.manifest.permissions
    }
}

/// Result of an installation attempt.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum InstallOutcome {
    /// The extension was installed.
    Installed,
    /// The same version was already installed; nothing changed.
    AlreadyInstalled,
}

/// Tracks installed extensions and enforces host compatibility.
#[derive(Debug)]
pub struct ExtensionEngine {
    host: Version,
    installed: BTreeMap<String, InstalledExtension>,
}

impl ExtensionEngine {
    /// Creates an engine for the given host API version.
    #[must_use]
    pub fn new(host: Version) -> Self {
        Self {
            host,
            installed: BTreeMap::new(),
        }
    }

    /// Host API version.
    #[must_use]
    pub fn host_version(&self) -> Version {
        self.host
    }

    /// Installs a manifest if it is compatible with this host.
    ///
    /// Installation is idempotent for the same id and version. A different version of an installed
    /// extension is rejected so that upgrades are an explicit operation.
    ///
    /// # Errors
    ///
    /// Returns [`Error::IncompatibleExtension`] when the host version is outside the manifest
    /// range, and [`Error::InvalidManifest`] when a different version is already installed.
    pub fn install(&mut self, manifest: Manifest) -> Result<InstallOutcome> {
        manifest.validate()?;
        if !manifest.is_compatible_with(self.host) {
            return Err(Error::IncompatibleExtension(format!(
                "{} requires host {}..{}, but this host is {}",
                manifest.id, manifest.api.min, manifest.api.max, self.host
            )));
        }

        if let Some(existing) = self.installed.get(&manifest.id) {
            if existing.manifest.version == manifest.version {
                return Ok(InstallOutcome::AlreadyInstalled);
            }
            return Err(Error::InvalidManifest(format!(
                "{} {} is already installed; uninstall it before installing {}",
                manifest.id, existing.manifest.version, manifest.version
            )));
        }

        let id = manifest.id.clone();
        self.installed.insert(
            id,
            InstalledExtension {
                manifest,
                enabled: true,
            },
        );
        Ok(InstallOutcome::Installed)
    }

    /// Returns an installed extension.
    #[must_use]
    pub fn get(&self, id: &str) -> Option<&InstalledExtension> {
        self.installed.get(id)
    }

    /// Lists installed extensions sorted by identifier.
    #[must_use]
    pub fn list(&self) -> Vec<&InstalledExtension> {
        self.installed.values().collect()
    }

    /// Enables or disables an installed extension.
    ///
    /// # Errors
    ///
    /// Returns [`Error::InvalidManifest`] when the extension is not installed.
    pub fn set_enabled(&mut self, id: &str, enabled: bool) -> Result<()> {
        let extension = self
            .installed
            .get_mut(id)
            .ok_or_else(|| Error::InvalidManifest(format!("{id} is not installed")))?;
        extension.enabled = enabled;
        Ok(())
    }

    /// Number of installed extensions.
    #[must_use]
    pub fn len(&self) -> usize {
        self.installed.len()
    }

    /// Whether no extension is installed.
    #[must_use]
    pub fn is_empty(&self) -> bool {
        self.installed.is_empty()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const MANIFEST: &str = r#"{
        "id": "dev.hiki.hello-world",
        "name": "Hello World",
        "version": "0.1.0",
        "publisher": "hiki",
        "api": { "min": "1.0.0", "max": "1.99.0" },
        "permissions": ["workspace.read"],
        "entry": { "kind": "typescript", "main": "dist/index.js" }
    }"#;

    fn manifest() -> Manifest {
        Manifest::parse(MANIFEST).unwrap()
    }

    #[test]
    fn installs_compatible_extension() {
        let mut engine = ExtensionEngine::new(Version::new(1, 0, 0));
        assert_eq!(
            engine.install(manifest()).unwrap(),
            InstallOutcome::Installed
        );
        assert_eq!(engine.len(), 1);
        assert!(engine.get("dev.hiki.hello-world").unwrap().enabled);
    }

    #[test]
    fn install_is_idempotent() {
        let mut engine = ExtensionEngine::new(Version::new(1, 0, 0));
        engine.install(manifest()).unwrap();
        assert_eq!(
            engine.install(manifest()).unwrap(),
            InstallOutcome::AlreadyInstalled
        );
        assert_eq!(engine.len(), 1);
    }

    #[test]
    fn rejects_incompatible_host() {
        let mut engine = ExtensionEngine::new(Version::new(2, 0, 0));
        assert!(matches!(
            engine.install(manifest()),
            Err(Error::IncompatibleExtension(_))
        ));
        assert!(engine.is_empty());
    }

    #[test]
    fn rejects_implicit_upgrade() {
        let mut engine = ExtensionEngine::new(Version::new(1, 0, 0));
        engine.install(manifest()).unwrap();
        let upgraded = MANIFEST.replace("\"0.1.0\"", "\"0.2.0\"");
        let error = engine
            .install(Manifest::parse(&upgraded).unwrap())
            .unwrap_err();
        assert!(matches!(error, Error::InvalidManifest(_)));
    }

    #[test]
    fn toggles_enabled_state() {
        let mut engine = ExtensionEngine::new(Version::new(1, 0, 0));
        engine.install(manifest()).unwrap();
        engine.set_enabled("dev.hiki.hello-world", false).unwrap();
        assert!(!engine.get("dev.hiki.hello-world").unwrap().enabled);
        assert!(engine.set_enabled("dev.hiki.missing", true).is_err());
    }

    #[test]
    fn lists_in_identifier_order() {
        let mut engine = ExtensionEngine::new(Version::new(1, 0, 0));
        engine.install(manifest()).unwrap();
        let second = MANIFEST
            .replace("dev.hiki.hello-world", "dev.hiki.alpha")
            .replace("Hello World", "Alpha");
        engine.install(Manifest::parse(&second).unwrap()).unwrap();
        let ids: Vec<&str> = engine
            .list()
            .iter()
            .map(|e| e.manifest.id.as_str())
            .collect();
        assert_eq!(ids, ["dev.hiki.alpha", "dev.hiki.hello-world"]);
    }
}
