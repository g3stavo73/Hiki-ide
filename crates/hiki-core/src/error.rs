use thiserror::Error;

/// Platform error shared by every Hiki component.
///
/// Each variant maps to a stable API error code so that consumers in other languages can react
/// without depending on Rust enum names.
#[derive(Debug, Clone, PartialEq, Eq, Error)]
pub enum Error {
    #[error("invalid identifier: {0}")]
    InvalidId(String),
    #[error("invalid name: {0}")]
    InvalidName(String),
    #[error("project not found: {0}")]
    ProjectNotFound(String),
    #[error("project already exists: {0}")]
    ProjectExists(String),
    #[error("document not found: {0}")]
    DocumentNotFound(String),
    #[error("stale revision: expected {expected}, got {actual}")]
    StaleRevision { expected: u64, actual: u64 },
    #[error("invalid range: {0}")]
    InvalidRange(String),
    #[error("unsupported operation: {0}")]
    UnsupportedOperation(String),
    #[error("invalid extension manifest: {0}")]
    InvalidManifest(String),
    #[error("incompatible extension: {0}")]
    IncompatibleExtension(String),
    #[error("engine already registered: {0}")]
    DuplicateEngine(String),
    #[error("no history available for {0}")]
    NoHistory(&'static str),
}

impl Error {
    /// Stable, language-independent error code.
    #[must_use]
    pub const fn code(&self) -> &'static str {
        match self {
            Self::InvalidId(_) => "invalid_id",
            Self::InvalidName(_) => "invalid_name",
            Self::ProjectNotFound(_) => "project_not_found",
            Self::ProjectExists(_) => "project_exists",
            Self::DocumentNotFound(_) => "document_not_found",
            Self::StaleRevision { .. } => "stale_revision",
            Self::InvalidRange(_) => "invalid_range",
            Self::UnsupportedOperation(_) => "unsupported_operation",
            Self::InvalidManifest(_) => "invalid_manifest",
            Self::IncompatibleExtension(_) => "incompatible_extension",
            Self::DuplicateEngine(_) => "duplicate_engine",
            Self::NoHistory(_) => "no_history",
        }
    }
}

/// Convenience alias used throughout the platform.
pub type Result<T> = std::result::Result<T, Error>;
