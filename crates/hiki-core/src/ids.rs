use std::fmt;

use serde::{Deserialize, Serialize};

use crate::{Error, Result};

const MAX_ID_LEN: usize = 64;

fn validate_id(value: &str) -> Result<()> {
    let valid_len = !value.is_empty() && value.len() <= MAX_ID_LEN;
    let valid_chars = value
        .chars()
        .all(|c| c.is_ascii_alphanumeric() || matches!(c, '-' | '_' | '.'));
    if valid_len && valid_chars && value != "." && value != ".." {
        Ok(())
    } else {
        Err(Error::InvalidId(value.to_owned()))
    }
}

macro_rules! id_type {
    ($(#[$meta:meta])* $name:ident) => {
        $(#[$meta])*
        #[derive(Debug, Clone, PartialEq, Eq, Hash, PartialOrd, Ord, Serialize, Deserialize)]
        #[serde(transparent)]
        pub struct $name(String);

        impl $name {
            /// Creates a validated identifier.
            pub fn new(value: impl Into<String>) -> Result<Self> {
                let value = value.into();
                validate_id(&value)?;
                Ok(Self(value))
            }

            /// Returns the identifier as a string slice.
            #[must_use]
            pub fn as_str(&self) -> &str {
                &self.0
            }
        }

        impl fmt::Display for $name {
            fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
                f.write_str(&self.0)
            }
        }

        impl std::str::FromStr for $name {
            type Err = Error;

            fn from_str(s: &str) -> Result<Self> {
                Self::new(s)
            }
        }
    };
}

id_type!(
    /// Opaque identifier of a Hiki project.
    ProjectId
);
id_type!(
    /// Opaque identifier of a Hiki workspace.
    WorkspaceId
);

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn accepts_valid_ids() {
        assert!(ProjectId::new("hiki-app").is_ok());
        assert!(ProjectId::new("dev.hiki.core_1").is_ok());
    }

    #[test]
    fn rejects_invalid_ids() {
        for bad in ["", "has space", "slash/inside", "..", "!"] {
            assert!(ProjectId::new(bad).is_err(), "should reject {bad:?}");
        }
    }

    #[test]
    fn rejects_overlong_ids() {
        assert!(ProjectId::new("a".repeat(65)).is_err());
    }

    #[test]
    fn serde_is_transparent() {
        let id = ProjectId::new("hiki").unwrap();
        let json = serde_json::to_string(&id).unwrap();
        assert_eq!(json, "\"hiki\"");
        let back: ProjectId = serde_json::from_str(&json).unwrap();
        assert_eq!(back, id);
    }
}
