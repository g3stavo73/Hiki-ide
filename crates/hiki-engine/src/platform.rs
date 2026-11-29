use std::collections::BTreeMap;
use std::sync::{Arc, Mutex, MutexGuard, PoisonError};

use hiki_api::{
    ApiEdit, ApiError, ApiPosition, ApiRange, ErrorCode, Handler, Operation, API_VERSION,
};
use hiki_core::{Error, Project, ProjectKind};
use hiki_editor_engine::{Edit, Editor, Position, Range};
use hiki_extension_engine::{ExtensionEngine, InstallOutcome, Manifest, Version};
use serde_json::{json, Value};

use crate::registry::{DescriptorEngine, EngineDescriptor, EngineRegistry};

/// The reference in-process Hiki API host.
///
/// It owns project state, an [`Editor`] and an [`ExtensionEngine`], and exposes them through the
/// public contract. One instance can serve many requests and is safe to share across threads.
#[derive(Debug)]
pub struct Platform {
    host: Version,
    registry: EngineRegistry,
    state: Mutex<State>,
}

#[derive(Debug)]
struct State {
    projects: BTreeMap<String, Project>,
    editor: Editor,
    extensions: ExtensionEngine,
}

impl Platform {
    /// Creates a platform with host API version 1.0.0.
    #[must_use]
    pub fn new() -> Self {
        Self::with_host_version(Version::new(1, 0, 0))
    }

    /// Creates a platform for a specific host API version.
    #[must_use]
    pub fn with_host_version(host: Version) -> Self {
        let mut registry = EngineRegistry::new();
        for descriptor in builtin_engines() {
            registry
                .register(Arc::new(DescriptorEngine::new(descriptor)))
                .expect("built-in engine ids are unique");
        }
        Self {
            host,
            registry,
            state: Mutex::new(State {
                projects: BTreeMap::new(),
                editor: Editor::new(),
                extensions: ExtensionEngine::new(host),
            }),
        }
    }

    /// Registry of engines known to this platform.
    #[must_use]
    pub fn registry(&self) -> &EngineRegistry {
        &self.registry
    }

    /// Host API version.
    #[must_use]
    pub fn host_version(&self) -> Version {
        self.host
    }

    /// Number of projects currently known to the platform.
    #[must_use]
    pub fn project_count(&self) -> usize {
        self.lock().projects.len()
    }

    fn lock(&self) -> MutexGuard<'_, State> {
        self.state.lock().unwrap_or_else(PoisonError::into_inner)
    }

    fn create_project(
        &self,
        name: String,
        kind: ProjectKind,
        root: String,
    ) -> Result<Value, ApiError> {
        let project =
            Project::new(name, kind, root).map_err(|error| ApiError::from_core(&error))?;
        let mut state = self.lock();
        let id = project.id.to_string();
        if state.projects.contains_key(&id) {
            return Err(ApiError::from_core(&Error::ProjectExists(id)));
        }
        state.projects.insert(id, project.clone());
        Ok(json!({ "project": project }))
    }

    fn list_projects(&self) -> Value {
        let state = self.lock();
        let projects: Vec<&Project> = state.projects.values().collect();
        json!({ "projects": projects })
    }

    fn get_project(&self, project_id: &str) -> Result<Value, ApiError> {
        let state = self.lock();
        let project = state
            .projects
            .get(project_id)
            .ok_or_else(|| ApiError::from_core(&Error::ProjectNotFound(project_id.to_owned())))?;
        Ok(json!({ "project": project }))
    }

    fn open_document(&self, project_id: &str, path: &str) -> Result<Value, ApiError> {
        let mut state = self.lock();
        if !state.projects.contains_key(project_id) {
            return Err(ApiError::from_core(&Error::ProjectNotFound(
                project_id.to_owned(),
            )));
        }
        let document_id = format!("{project_id}:{path}");
        state.editor.open(document_id.clone(), "");
        let snapshot = state
            .editor
            .snapshot(&document_id)
            .map_err(|error| ApiError::from_core(&error))?;
        Ok(json!({
            "document": {
                "id": snapshot.id,
                "text": snapshot.text,
                "revision": snapshot.revision,
            }
        }))
    }

    fn apply_edits(
        &self,
        document_id: &str,
        revision: u64,
        edits: &[ApiEdit],
    ) -> Result<Value, ApiError> {
        let edits: Vec<Edit> = edits
            .iter()
            .map(|edit| Edit::new(to_range(edit.range), edit.text.clone()))
            .collect();
        let mut state = self.lock();
        let revision = state
            .editor
            .apply(document_id, revision, &edits)
            .map_err(|error| ApiError::from_core(&error))?;
        Ok(json!({ "revision": revision }))
    }

    fn install_extension(&self, manifest: &Value) -> Result<Value, ApiError> {
        let raw = serde_json::to_string(manifest)
            .map_err(|error| ApiError::new(ErrorCode::InvalidManifest, error.to_string()))?;
        let manifest = Manifest::parse(&raw).map_err(|error| ApiError::from_core(&error))?;
        let id = manifest.id.clone();
        let version = manifest.version.to_string();
        let mut state = self.lock();
        let outcome = state
            .extensions
            .install(manifest)
            .map_err(|error| ApiError::from_core(&error))?;
        let status = match outcome {
            InstallOutcome::Installed => "installed",
            InstallOutcome::AlreadyInstalled => "already_installed",
        };
        Ok(json!({ "extension": { "id": id, "version": version, "status": status } }))
    }
}

impl Default for Platform {
    fn default() -> Self {
        Self::new()
    }
}

impl Handler for Platform {
    fn handle(&self, operation: Operation) -> Result<Value, ApiError> {
        match operation {
            Operation::SystemCapabilities => Ok(json!({
                "api_version": API_VERSION,
                "host_version": self.host.to_string(),
                "engines": self.registry.descriptors(),
                "health": self.registry.health(),
            })),
            Operation::ProjectCreate { name, kind, root } => self.create_project(name, kind, root),
            Operation::ProjectList => Ok(self.list_projects()),
            Operation::ProjectGet { project_id } => self.get_project(&project_id),
            Operation::DocumentOpen { project_id, path } => self.open_document(&project_id, &path),
            Operation::DocumentApplyEdits {
                document_id,
                revision,
                edits,
            } => self.apply_edits(&document_id, revision, &edits),
            Operation::ExtensionInstall { manifest } => self.install_extension(&manifest),
        }
    }
}

fn builtin_engines() -> Vec<EngineDescriptor> {
    vec![
        EngineDescriptor {
            id: "editor".to_owned(),
            name: "Hiki Editor Engine".to_owned(),
            version: env!("CARGO_PKG_VERSION").to_owned(),
            capabilities: vec![
                "document.open".to_owned(),
                "document.apply_edits".to_owned(),
                "history.undo".to_owned(),
                "history.redo".to_owned(),
            ],
        },
        EngineDescriptor {
            id: "extensions".to_owned(),
            name: "Hiki Extension Engine".to_owned(),
            version: env!("CARGO_PKG_VERSION").to_owned(),
            capabilities: vec!["extension.install".to_owned(), "extension.list".to_owned()],
        },
    ]
}

fn to_position(position: ApiPosition) -> Position {
    Position::new(position.line, position.column)
}

fn to_range(range: ApiRange) -> Range {
    Range::new(to_position(range.start), to_position(range.end))
}

#[cfg(test)]
mod tests {
    use hiki_api::{handle_json, Response, ResponseBody};

    use super::*;

    const EXTENSION: &str = r#"{
        "id": "dev.hiki.hello-world",
        "name": "Hello World",
        "version": "0.1.0",
        "publisher": "hiki",
        "api": { "min": "1.0.0", "max": "1.99.0" },
        "permissions": ["workspace.read"],
        "entry": { "kind": "typescript", "main": "dist/index.js" }
    }"#;

    fn call(platform: &Platform, request: &str) -> Response {
        serde_json::from_str(&handle_json(platform, request)).unwrap()
    }

    fn result(response: Response) -> Value {
        match response.body {
            ResponseBody::Ok { result } => result,
            ResponseBody::Error { error } => panic!("unexpected error: {error:?}"),
        }
    }

    #[test]
    fn reports_capabilities() {
        let platform = Platform::new();
        let response = call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"c1","op":{"op":"system_capabilities"}}"#,
        );
        let result = result(response);
        assert_eq!(result["api_version"], 1);
        assert_eq!(result["engines"][0]["id"], "editor");
        assert_eq!(result["engines"][1]["id"], "extensions");
    }

    #[test]
    fn manages_projects() {
        let platform = Platform::new();
        let created = result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"p1","op":{"op":"project_create","name":"Demo App","kind":"application","root":"/work"}}"#,
        ));
        assert_eq!(created["project"]["id"], "demo-app");

        let listed = result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"p2","op":{"op":"project_list"}}"#,
        ));
        assert_eq!(listed["projects"].as_array().unwrap().len(), 1);

        let duplicate = call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"p3","op":{"op":"project_create","name":"Demo App","kind":"application","root":"/work"}}"#,
        );
        assert_eq!(duplicate.error_code(), Some("project_exists"));
    }

    #[test]
    fn rejects_unknown_project() {
        let platform = Platform::new();
        let response = call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"p4","op":{"op":"project_get","project_id":"missing"}}"#,
        );
        assert_eq!(response.error_code(), Some("project_not_found"));
    }

    #[test]
    fn opens_and_edits_documents() {
        let platform = Platform::new();
        result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"d0","op":{"op":"project_create","name":"Demo","kind":"application","root":"/work"}}"#,
        ));
        let opened = result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"d1","op":{"op":"document_open","project_id":"demo","path":"src/main.kt"}}"#,
        ));
        assert_eq!(opened["document"]["id"], "demo:src/main.kt");
        assert_eq!(opened["document"]["revision"], 0);

        let edited = result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"d2","op":{"op":"document_apply_edits","document_id":"demo:src/main.kt","revision":0,"edits":[{"range":{"start":{"line":0,"column":0},"end":{"line":0,"column":0}},"text":"fun main() {}"}]}}"#,
        ));
        assert_eq!(edited["revision"], 1);

        let reopened = result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"d3","op":{"op":"document_open","project_id":"demo","path":"src/main.kt"}}"#,
        ));
        assert_eq!(reopened["document"]["text"], "fun main() {}");
        assert_eq!(reopened["document"]["revision"], 1);
    }

    #[test]
    fn rejects_stale_document_revision() {
        let platform = Platform::new();
        result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"s0","op":{"op":"project_create","name":"Demo","kind":"application","root":"/work"}}"#,
        ));
        result(call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"s1","op":{"op":"document_open","project_id":"demo","path":"a.txt"}}"#,
        ));
        let response = call(
            &platform,
            r#"{"api":"hiki","version":1,"id":"s2","op":{"op":"document_apply_edits","document_id":"demo:a.txt","revision":5,"edits":[]}}"#,
        );
        assert_eq!(response.error_code(), Some("stale_revision"));
    }

    #[test]
    fn installs_extensions() {
        let platform = Platform::new();
        let manifest: Value = serde_json::from_str(EXTENSION).unwrap();
        let installed = result(call(
            &platform,
            &json!({
                "api": "hiki",
                "version": 1,
                "id": "e1",
                "op": { "op": "extension_install", "manifest": manifest }
            })
            .to_string(),
        ));
        assert_eq!(installed["extension"]["status"], "installed");

        let incompatible: Value = serde_json::from_str(&EXTENSION.replace(
            "\"min\": \"1.0.0\", \"max\": \"1.99.0\"",
            "\"min\": \"0.1.0\", \"max\": \"0.9.0\"",
        ))
        .unwrap();
        let response = call(
            &platform,
            &json!({
                "api": "hiki",
                "version": 1,
                "id": "e2",
                "op": { "op": "extension_install", "manifest": incompatible }
            })
            .to_string(),
        );
        assert_eq!(response.error_code(), Some("incompatible_extension"));
    }
}
