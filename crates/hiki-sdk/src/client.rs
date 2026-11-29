use std::sync::atomic::{AtomicU64, Ordering};

use hiki_api::{
    ApiEdit, DocumentPayload, ErrorCode, Operation, Request, Response, ResponseBody, API_NAME,
    API_VERSION,
};
use hiki_core::{Project, ProjectKind};
use serde::de::DeserializeOwned;
use serde::Deserialize;
use serde_json::Value;

use crate::{SdkError, Transport};

/// Client for the Hiki API.
#[derive(Debug)]
pub struct HikiClient<T: Transport> {
    transport: T,
    next_id: AtomicU64,
}

impl<T: Transport> HikiClient<T> {
    /// Creates a client over a transport.
    #[must_use]
    pub fn new(transport: T) -> Self {
        Self {
            transport,
            next_id: AtomicU64::new(1),
        }
    }

    /// Borrows the underlying transport.
    #[must_use]
    pub fn transport(&self) -> &T {
        &self.transport
    }

    /// Sends one operation and returns its raw result payload.
    ///
    /// # Errors
    ///
    /// Returns [`SdkError::Transport`] for transport failures, [`SdkError::Protocol`] for malformed
    /// or incompatible responses, and [`SdkError::Api`] when the platform rejects the operation.
    pub fn request(&self, operation: Operation) -> Result<Value, SdkError> {
        let id = self.next_id.fetch_add(1, Ordering::Relaxed);
        let request = Request::new(format!("sdk-{id}"), operation);
        let payload = serde_json::to_string(&request)
            .map_err(|error| SdkError::Protocol(format!("request encoding failed: {error}")))?;

        let raw = self.transport.send(&payload)?;
        let response: Response = serde_json::from_str(&raw)
            .map_err(|error| SdkError::Protocol(format!("response decoding failed: {error}")))?;

        if response.api != API_NAME || response.version != API_VERSION {
            return Err(SdkError::Protocol(format!(
                "unexpected envelope: api `{}`, version {}",
                response.api, response.version
            )));
        }

        match response.body {
            ResponseBody::Ok { result } => Ok(result),
            ResponseBody::Error { error } => Err(SdkError::Api {
                code: error.code,
                message: error.message,
            }),
        }
    }

    /// Reports API capabilities and registered engines.
    ///
    /// # Errors
    ///
    /// See [`HikiClient::request`].
    pub fn capabilities(&self) -> Result<Value, SdkError> {
        self.request(Operation::SystemCapabilities)
    }

    /// Creates a project.
    ///
    /// # Errors
    ///
    /// See [`HikiClient::request`].
    pub fn create_project(
        &self,
        name: impl Into<String>,
        kind: ProjectKind,
        root: impl Into<String>,
    ) -> Result<Project, SdkError> {
        let result = self.request(Operation::ProjectCreate {
            name: name.into(),
            kind,
            root: root.into(),
        })?;
        decode::<ProjectEnvelope>(result, "project").map(|envelope| envelope.project)
    }

    /// Lists projects.
    ///
    /// # Errors
    ///
    /// See [`HikiClient::request`].
    pub fn list_projects(&self) -> Result<Vec<Project>, SdkError> {
        let result = self.request(Operation::ProjectList)?;
        decode::<ProjectsEnvelope>(result, "projects").map(|envelope| envelope.projects)
    }

    /// Opens a document and returns its text.
    ///
    /// # Errors
    ///
    /// See [`HikiClient::request`].
    pub fn open_document(
        &self,
        project_id: impl Into<String>,
        path: impl Into<String>,
    ) -> Result<DocumentPayload, SdkError> {
        let result = self.request(Operation::DocumentOpen {
            project_id: project_id.into(),
            path: path.into(),
        })?;
        decode::<DocumentEnvelope>(result, "document").map(|envelope| envelope.document)
    }

    /// Applies edits and returns the new revision.
    ///
    /// # Errors
    ///
    /// See [`HikiClient::request`].
    pub fn apply_edits(
        &self,
        document_id: impl Into<String>,
        revision: u64,
        edits: Vec<ApiEdit>,
    ) -> Result<u64, SdkError> {
        let result = self.request(Operation::DocumentApplyEdits {
            document_id: document_id.into(),
            revision,
            edits,
        })?;
        decode::<RevisionEnvelope>(result, "revision").map(|envelope| envelope.revision)
    }

    /// Installs an extension from a manifest value.
    ///
    /// # Errors
    ///
    /// See [`HikiClient::request`].
    pub fn install_extension(&self, manifest: Value) -> Result<Value, SdkError> {
        self.request(Operation::ExtensionInstall { manifest })
    }
}

#[derive(Debug, Deserialize)]
struct ProjectEnvelope {
    project: Project,
}

#[derive(Debug, Deserialize)]
struct ProjectsEnvelope {
    projects: Vec<Project>,
}

#[derive(Debug, Deserialize)]
struct DocumentEnvelope {
    document: DocumentPayload,
}

#[derive(Debug, Deserialize)]
struct RevisionEnvelope {
    revision: u64,
}

fn decode<U: DeserializeOwned>(value: Value, what: &str) -> Result<U, SdkError> {
    serde_json::from_value(value)
        .map_err(|error| SdkError::Protocol(format!("invalid {what} payload: {error}")))
}

impl From<ErrorCode> for SdkError {
    fn from(code: ErrorCode) -> Self {
        Self::Api {
            code,
            message: code.as_str().to_owned(),
        }
    }
}

#[cfg(test)]
mod tests {
    use std::sync::Mutex;

    use super::*;

    #[derive(Debug)]
    struct FakeTransport {
        response: String,
        requests: Mutex<Vec<String>>,
    }

    impl FakeTransport {
        fn ok(result: Value) -> Self {
            Self {
                response: serde_json::to_string(&Response::ok("sdk-1", result)).unwrap(),
                requests: Mutex::new(Vec::new()),
            }
        }

        fn error(code: ErrorCode) -> Self {
            Self {
                response: serde_json::to_string(&Response::error(
                    "sdk-1",
                    hiki_api::ApiError::new(code, "nope"),
                ))
                .unwrap(),
                requests: Mutex::new(Vec::new()),
            }
        }
    }

    impl Transport for FakeTransport {
        fn send(&self, request: &str) -> Result<String, SdkError> {
            self.requests.lock().unwrap().push(request.to_owned());
            Ok(self.response.clone())
        }
    }

    #[test]
    fn creates_project_and_sends_envelope() {
        let transport = FakeTransport::ok(serde_json::json!({
            "project": {
                "id": "demo",
                "name": "Demo",
                "kind": "application",
                "root": "/work",
                "workspaces": []
            }
        }));
        let client = HikiClient::new(transport);
        let project = client
            .create_project("Demo", ProjectKind::Application, "/work")
            .unwrap();
        assert_eq!(project.id.as_str(), "demo");

        let requests = client.transport().requests.lock().unwrap();
        assert_eq!(requests.len(), 1);
        let sent: Value = serde_json::from_str(&requests[0]).unwrap();
        assert_eq!(sent["op"]["op"], "project_create");
        assert_eq!(sent["api"], "hiki");
    }

    #[test]
    fn lists_projects() {
        let transport = FakeTransport::ok(serde_json::json!({ "projects": [] }));
        let client = HikiClient::new(transport);
        assert_eq!(client.list_projects().unwrap().len(), 0);
    }

    #[test]
    fn maps_api_errors() {
        let client = HikiClient::new(FakeTransport::error(ErrorCode::ProjectNotFound));
        let error = client.list_projects().unwrap_err();
        assert_eq!(error.code(), Some(ErrorCode::ProjectNotFound));
    }

    #[test]
    fn rejects_incompatible_response() {
        let transport = FakeTransport {
            response: serde_json::json!({
                "api": "hiki",
                "version": 99,
                "id": "sdk-1",
                "status": "ok",
                "result": {}
            })
            .to_string(),
            requests: Mutex::new(Vec::new()),
        };
        let client = HikiClient::new(transport);
        assert!(matches!(client.capabilities(), Err(SdkError::Protocol(_))));
    }

    #[test]
    fn reports_invalid_payloads() {
        let client = HikiClient::new(FakeTransport::ok(serde_json::json!({ "wrong": true })));
        assert!(matches!(client.list_projects(), Err(SdkError::Protocol(_))));
    }

    #[test]
    fn propagates_transport_errors() {
        struct Broken;

        impl Transport for Broken {
            fn send(&self, _request: &str) -> Result<String, SdkError> {
                Err(SdkError::Transport("offline".to_owned()))
            }
        }

        let client = HikiClient::new(Broken);
        assert!(matches!(client.capabilities(), Err(SdkError::Transport(_))));
    }
}
