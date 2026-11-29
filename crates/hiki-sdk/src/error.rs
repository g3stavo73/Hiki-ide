use hiki_api::ErrorCode;
use thiserror::Error;

/// Errors surfaced by the Hiki SDK.
#[derive(Debug, Clone, PartialEq, Eq, Error)]
pub enum SdkError {
    #[error("transport failure: {0}")]
    Transport(String),
    #[error("protocol error: {0}")]
    Protocol(String),
    #[error("api error `{code:?}`: {message}")]
    Api { code: ErrorCode, message: String },
}

impl SdkError {
    /// Returns the API error code when the failure came from the platform.
    #[must_use]
    pub fn code(&self) -> Option<ErrorCode> {
        match self {
            Self::Api { code, .. } => Some(*code),
            Self::Transport(_) | Self::Protocol(_) => None,
        }
    }
}
