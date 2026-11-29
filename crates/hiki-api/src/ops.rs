use serde::{Deserialize, Serialize};

use hiki_core::{Project, ProjectKind};

use crate::{ApiError, API_NAME, API_VERSION};

/// A position in a document. Columns count UTF-16 code units, matching Android's text model.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Serialize, Deserialize)]
pub struct ApiPosition {
    pub line: u32,
    pub column: u32,
}

/// A half-open range in a document.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct ApiRange {
    pub start: ApiPosition,
    pub end: ApiPosition,
}

/// A replacement of `range` with `text`.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ApiEdit {
    pub range: ApiRange,
    pub text: String,
}

/// One operation of the v1 contract.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(tag = "op", rename_all = "snake_case")]
pub enum Operation {
    /// Reports the API version and registered engines.
    SystemCapabilities,
    /// Creates a project.
    ProjectCreate {
        name: String,
        kind: ProjectKind,
        root: String,
    },
    /// Lists projects.
    ProjectList,
    /// Returns one project.
    ProjectGet { project_id: String },
    /// Opens a document, returning its text.
    DocumentOpen { project_id: String, path: String },
    /// Applies a batch of edits to a document.
    DocumentApplyEdits {
        document_id: String,
        revision: u64,
        edits: Vec<ApiEdit>,
    },
    /// Installs an extension from its manifest.
    ExtensionInstall { manifest: serde_json::Value },
}

/// Request envelope.
///
/// The operation is nested under `op` so that operation parameters are grouped and cannot collide
/// with envelope fields.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Request {
    pub api: String,
    pub version: u32,
    pub id: String,
    #[serde(rename = "op")]
    pub operation: Operation,
}

impl Request {
    /// Builds a request for the current API version.
    #[must_use]
    pub fn new(id: impl Into<String>, operation: Operation) -> Self {
        Self {
            api: API_NAME.to_owned(),
            version: API_VERSION,
            id: id.into(),
            operation,
        }
    }
}

/// Response body: exactly one of a result or an error.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(tag = "status", rename_all = "snake_case")]
pub enum ResponseBody {
    /// Successful result payload.
    Ok { result: serde_json::Value },
    /// Failed result payload.
    Error { error: ApiError },
}

/// Response envelope.
#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct Response {
    pub api: String,
    pub version: u32,
    pub id: String,
    #[serde(flatten)]
    pub body: ResponseBody,
}

impl<'de> Deserialize<'de> for Response {
    fn deserialize<D: serde::Deserializer<'de>>(
        deserializer: D,
    ) -> std::result::Result<Self, D::Error> {
        #[derive(Deserialize)]
        struct Raw {
            api: String,
            version: u32,
            id: String,
            #[serde(flatten)]
            body: serde_json::Map<String, serde_json::Value>,
        }

        let raw = Raw::deserialize(deserializer)?;
        let body = serde_json::from_value(serde_json::Value::Object(raw.body))
            .map_err(serde::de::Error::custom)?;
        Ok(Self {
            api: raw.api,
            version: raw.version,
            id: raw.id,
            body,
        })
    }
}

impl Response {
    /// Builds a successful response.
    #[must_use]
    pub fn ok(id: impl Into<String>, result: serde_json::Value) -> Self {
        Self {
            api: API_NAME.to_owned(),
            version: API_VERSION,
            id: id.into(),
            body: ResponseBody::Ok { result },
        }
    }

    /// Builds a failed response.
    #[must_use]
    pub fn error(id: impl Into<String>, error: ApiError) -> Self {
        Self {
            api: API_NAME.to_owned(),
            version: API_VERSION,
            id: id.into(),
            body: ResponseBody::Error { error },
        }
    }

    /// Returns the error code of a failed response.
    #[must_use]
    pub fn error_code(&self) -> Option<&'static str> {
        match &self.body {
            ResponseBody::Ok { .. } => None,
            ResponseBody::Error { error } => Some(error.code.as_str()),
        }
    }
}

/// Result payload of `project.list`.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ProjectsResult {
    pub projects: Vec<Project>,
}

/// Result payload of `project.get` and `project.create`.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct DocumentsResult {
    pub document: DocumentPayload,
}

/// A document returned by `document.open`.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct DocumentPayload {
    pub id: String,
    pub text: String,
    pub revision: u64,
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn request_round_trips() {
        let request = Request::new(
            "r1",
            Operation::ProjectCreate {
                name: "Hiki".to_owned(),
                kind: ProjectKind::Application,
                root: "/work".to_owned(),
            },
        );
        let json = serde_json::to_string(&request).unwrap();
        assert!(json.contains("\"op\":\"project_create\""));
        assert!(json.contains("\"api\":\"hiki\""));
        let back: Request = serde_json::from_str(&json).unwrap();
        assert_eq!(back, request);
    }

    #[test]
    fn unit_operation_round_trips() {
        let json = r#"{"api":"hiki","version":1,"id":"r1","op":{"op":"system_capabilities"}}"#;
        let request: Request = serde_json::from_str(json).unwrap();
        assert_eq!(request.operation, Operation::SystemCapabilities);
        assert_eq!(serde_json::to_string(&request).unwrap(), json);
    }

    #[test]
    fn response_round_trips() {
        let response = Response::ok("r1", serde_json::json!({ "ok": true }));
        let json = serde_json::to_string(&response).unwrap();
        assert!(json.contains("\"status\":\"ok\""));
        let back: Response = serde_json::from_str(&json).unwrap();
        assert_eq!(back, response);
    }

    #[test]
    fn error_response_reports_code() {
        let response = Response::error("r1", ApiError::protocol("bad"));
        assert_eq!(response.error_code(), Some("protocol_error"));
    }
}
