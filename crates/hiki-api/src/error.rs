use serde::{Deserialize, Serialize};

use hiki_core::Error;

/// Stable error codes of the public contract.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum ErrorCode {
    /// The request envelope was malformed or used an unknown API/version.
    ProtocolError,
    /// The requested operation does not exist in this API version.
    UnsupportedOperation,
    /// An identifier failed validation.
    InvalidId,
    /// A name or path failed validation.
    InvalidName,
    /// The project does not exist.
    ProjectNotFound,
    /// The project already exists.
    ProjectExists,
    /// The document does not exist.
    DocumentNotFound,
    /// The caller edited a stale revision.
    StaleRevision,
    /// An edit range was invalid.
    InvalidRange,
    /// The extension manifest was invalid.
    InvalidManifest,
    /// The extension does not support this host.
    IncompatibleExtension,
    /// The requested history operation is not available.
    NoHistory,
    /// An unexpected internal failure.
    Internal,
}

impl ErrorCode {
    /// Stable string form used on the wire.
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::ProtocolError => "protocol_error",
            Self::UnsupportedOperation => "unsupported_operation",
            Self::InvalidId => "invalid_id",
            Self::InvalidName => "invalid_name",
            Self::ProjectNotFound => "project_not_found",
            Self::ProjectExists => "project_exists",
            Self::DocumentNotFound => "document_not_found",
            Self::StaleRevision => "stale_revision",
            Self::InvalidRange => "invalid_range",
            Self::InvalidManifest => "invalid_manifest",
            Self::IncompatibleExtension => "incompatible_extension",
            Self::NoHistory => "no_history",
            Self::Internal => "internal_error",
        }
    }
}

/// Error payload of a failed response.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ApiError {
    pub code: ErrorCode,
    pub message: String,
}

impl ApiError {
    /// Creates an error with an explicit code.
    #[must_use]
    pub fn new(code: ErrorCode, message: impl Into<String>) -> Self {
        Self {
            code,
            message: message.into(),
        }
    }

    /// Creates a protocol error.
    #[must_use]
    pub fn protocol(message: impl Into<String>) -> Self {
        Self::new(ErrorCode::ProtocolError, message)
    }

    /// Maps a platform error to the public contract.
    #[must_use]
    pub fn from_core(error: &Error) -> Self {
        let code = match error {
            Error::InvalidId(_) => ErrorCode::InvalidId,
            Error::InvalidName(_) => ErrorCode::InvalidName,
            Error::ProjectNotFound(_) => ErrorCode::ProjectNotFound,
            Error::ProjectExists(_) => ErrorCode::ProjectExists,
            Error::DocumentNotFound(_) => ErrorCode::DocumentNotFound,
            Error::StaleRevision { .. } => ErrorCode::StaleRevision,
            Error::InvalidRange(_) => ErrorCode::InvalidRange,
            Error::InvalidManifest(_) => ErrorCode::InvalidManifest,
            Error::IncompatibleExtension(_) => ErrorCode::IncompatibleExtension,
            Error::NoHistory(_) => ErrorCode::NoHistory,
            Error::UnsupportedOperation(_) | Error::DuplicateEngine(_) => {
                ErrorCode::UnsupportedOperation
            }
        };
        Self::new(code, error.to_string())
    }
}
