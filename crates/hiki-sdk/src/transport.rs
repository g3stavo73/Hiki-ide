use std::sync::Arc;

use hiki_api::Handler;

use crate::SdkError;

/// Carries a serialized request to the platform and returns the serialized response.
pub trait Transport: Send + Sync {
    /// Sends one request envelope and returns one response envelope.
    ///
    /// # Errors
    ///
    /// Returns [`SdkError::Transport`] when the request could not be delivered or the reply could
    /// not be read.
    fn send(&self, request: &str) -> Result<String, SdkError>;
}

/// Calls a [`Handler`] directly, without serialization boundaries beyond the contract.
#[derive(Debug, Clone)]
pub struct InProcessTransport<H: Handler> {
    handler: Arc<H>,
}

impl<H: Handler> InProcessTransport<H> {
    /// Wraps a handler.
    #[must_use]
    pub fn new(handler: Arc<H>) -> Self {
        Self { handler }
    }
}

impl<H: Handler> Transport for InProcessTransport<H> {
    fn send(&self, request: &str) -> Result<String, SdkError> {
        Ok(hiki_api::handle_json(self.handler.as_ref(), request))
    }
}
