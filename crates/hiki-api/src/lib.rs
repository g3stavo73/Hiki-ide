//! The public Hiki API contract.
//!
//! The contract is transport-neutral: the same envelopes travel through in-process calls, the C
//! ABI in `native/hiki-ffi` and any future local IPC. Consumers in other languages implement it
//! from [`schemas/hiki-api.schema.json`](../../../schemas/hiki-api.schema.json) without depending on Rust.

mod error;
mod ops;

pub use error::{ApiError, ErrorCode};
pub use ops::{
    ApiEdit, ApiPosition, ApiRange, DocumentPayload, DocumentsResult, Operation, ProjectsResult,
    Request, Response, ResponseBody,
};

/// Name of the API carried in every envelope.
pub const API_NAME: &str = "hiki";

/// Major version of the contract.
pub const API_VERSION: u32 = 1;

/// Behaviour required from a platform host.
pub trait Handler: Send + Sync {
    /// Handles one operation and returns the JSON payload for a successful response.
    ///
    /// # Errors
    ///
    /// Returns an [`ApiError`] when the operation cannot be completed.
    fn handle(&self, operation: Operation) -> Result<serde_json::Value, ApiError>;
}

/// Dispatches a JSON request through `handler` and returns a JSON response.
///
/// This function never panics on malformed input: protocol problems become error responses.
#[must_use]
pub fn handle_json(handler: &dyn Handler, input: &str) -> String {
    let request = match serde_json::from_str::<Request>(input) {
        Ok(request) => request,
        Err(err) => {
            return error_response("", ApiError::protocol(format!("malformed request: {err}")))
        }
    };

    let response = if request.api != API_NAME {
        Response::error(
            request.id.clone(),
            ApiError::protocol(format!("unknown api: {}", request.api)),
        )
    } else if request.version != API_VERSION {
        Response::error(
            request.id.clone(),
            ApiError::protocol(format!(
                "unsupported version {}, expected {API_VERSION}",
                request.version
            )),
        )
    } else {
        match handler.handle(request.operation) {
            Ok(result) => Response::ok(request.id.clone(), result),
            Err(error) => Response::error(request.id.clone(), error),
        }
    };

    serde_json::to_string(&response).unwrap_or_else(|err| {
        error_response(
            "",
            ApiError::protocol(format!("response encoding failed: {err}")),
        )
    })
}

fn error_response(id: &str, error: ApiError) -> String {
    serde_json::to_string(&Response::error(id.to_owned(), error))
        .unwrap_or_else(|_| r#"{"api":"hiki","version":1,"id":"","status":"error","error":{"code":"protocol_error","message":"unencodable error"}}"#.to_owned())
}

#[cfg(test)]
mod tests {
    use super::*;

    struct Echo;

    impl Handler for Echo {
        fn handle(&self, operation: Operation) -> Result<serde_json::Value, ApiError> {
            match operation {
                Operation::ProjectList => Ok(serde_json::json!({ "projects": [] })),
                _ => Err(ApiError::new(ErrorCode::UnsupportedOperation, "nope")),
            }
        }
    }

    #[test]
    fn dispatches_known_operation() {
        let request = r#"{"api":"hiki","version":1,"id":"r1","op":{"op":"project_list"}}"#;
        let response: Response = serde_json::from_str(&handle_json(&Echo, request)).unwrap();
        assert_eq!(response.id, "r1");
        assert_eq!(
            response.body,
            ResponseBody::Ok {
                result: serde_json::json!({ "projects": [] })
            }
        );
    }

    #[test]
    fn rejects_malformed_json() {
        let response: Response = serde_json::from_str(&handle_json(&Echo, "{not json")).unwrap();
        assert_eq!(response.error_code(), Some("protocol_error"));
    }

    #[test]
    fn rejects_unknown_api() {
        let request = r#"{"api":"other","version":1,"id":"r2","op":{"op":"project_list"}}"#;
        let response: Response = serde_json::from_str(&handle_json(&Echo, request)).unwrap();
        assert_eq!(response.error_code(), Some("protocol_error"));
    }

    #[test]
    fn rejects_unknown_version() {
        let request = r#"{"api":"hiki","version":9,"id":"r3","op":{"op":"project_list"}}"#;
        let response: Response = serde_json::from_str(&handle_json(&Echo, request)).unwrap();
        assert_eq!(response.error_code(), Some("protocol_error"));
    }

    #[test]
    fn maps_handler_errors() {
        let request = r#"{"api":"hiki","version":1,"id":"r4","op":{"op":"system_capabilities"}}"#;
        let response: Response = serde_json::from_str(&handle_json(&Echo, request)).unwrap();
        assert_eq!(response.error_code(), Some("unsupported_operation"));
    }
}
