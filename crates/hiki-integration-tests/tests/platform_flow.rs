#![allow(unsafe_code)]

//! Cross-component integration tests.
//!
//! These tests exercise the real code paths of the monorepo: the API contract, the engine host,
//! the editor and extension engines, the Rust SDK and the C ABI.

use std::ffi::{CStr, CString};
use std::os::raw::c_char;
use std::sync::Arc;

use hiki_api::{handle_json, Response, ResponseBody};
use hiki_engine::Platform;
use hiki_sdk::{HikiClient, InProcessTransport, ProjectKind};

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

fn result(response: Response) -> serde_json::Value {
    match response.body {
        ResponseBody::Ok { result } => result,
        ResponseBody::Error { error } => panic!("unexpected error: {error:?}"),
    }
}

#[test]
fn api_round_trip_across_components() {
    let platform = Platform::new();

    let capabilities = result(call(
        &platform,
        r#"{"api":"hiki","version":1,"id":"i1","op":{"op":"system_capabilities"}}"#,
    ));
    assert_eq!(capabilities["api_version"], 1);
    assert_eq!(capabilities["engines"].as_array().unwrap().len(), 2);

    let project = result(call(
        &platform,
        r#"{"api":"hiki","version":1,"id":"i2","op":{"op":"project_create","name":"Hiki Demo","kind":"application","root":"/work/demo"}}"#,
    ));
    assert_eq!(project["project"]["id"], "hiki-demo");

    let document = result(call(
        &platform,
        r#"{"api":"hiki","version":1,"id":"i3","op":{"op":"document_open","project_id":"hiki-demo","path":"README.md"}}"#,
    ));
    assert_eq!(document["document"]["id"], "hiki-demo:README.md");
    assert_eq!(document["document"]["text"], "");

    let edited = result(call(
        &platform,
        r##"{"api":"hiki","version":1,"id":"i4","op":{"op":"document_apply_edits","document_id":"hiki-demo:README.md","revision":0,"edits":[{"range":{"start":{"line":0,"column":0},"end":{"line":0,"column":0}},"text":"# Hiki\n"}]}}"##,
    ));
    assert_eq!(edited["revision"], 1);

    let manifest: serde_json::Value = serde_json::from_str(EXTENSION).unwrap();
    let installed = result(call(
        &platform,
        &serde_json::json!({
            "api": "hiki",
            "version": 1,
            "id": "i5",
            "op": { "op": "extension_install", "manifest": manifest }
        })
        .to_string(),
    ));
    assert_eq!(installed["extension"]["id"], "dev.hiki.hello-world");
    assert_eq!(installed["extension"]["status"], "installed");
}

#[test]
fn sdk_uses_in_process_transport() {
    let platform = Arc::new(Platform::new());
    let client = HikiClient::new(InProcessTransport::new(Arc::clone(&platform)));

    let project = client
        .create_project("SDK Demo", ProjectKind::Library, "/work/sdk")
        .unwrap();
    assert_eq!(project.id.as_str(), "sdk-demo");

    let projects = client.list_projects().unwrap();
    assert_eq!(projects.len(), 1);
    assert_eq!(projects[0].id, project.id);

    let document = client.open_document("sdk-demo", "lib.rs").unwrap();
    assert_eq!(document.revision, 0);

    let revision = client
        .apply_edits(
            document.id,
            0,
            vec![hiki_sdk::ApiEdit {
                range: hiki_sdk::ApiRange {
                    start: hiki_sdk::ApiPosition { line: 0, column: 0 },
                    end: hiki_sdk::ApiPosition { line: 0, column: 0 },
                },
                text: "pub fn main() {}".to_owned(),
            }],
        )
        .unwrap();
    assert_eq!(revision, 1);

    let missing = client.open_document("nope", "x").unwrap_err();
    assert_eq!(missing.code(), Some(hiki_sdk::ErrorCode::ProjectNotFound));
}

#[test]
fn ffi_exposes_the_same_contract() {
    fn dispatch(request: &str) -> serde_json::Value {
        let input = CString::new(request).unwrap();
        let mut output: *mut c_char = std::ptr::null_mut();
        let status = unsafe { hiki_ffi::hiki_dispatch(input.as_ptr(), &raw mut output) };
        assert_eq!(status, 0);
        let response = unsafe { CStr::from_ptr(output) }
            .to_str()
            .unwrap()
            .to_owned();
        unsafe { hiki_ffi::hiki_string_free(output) };
        serde_json::from_str(&response).unwrap()
    }

    assert_eq!(hiki_ffi::hiki_abi_version(), 1);
    assert_eq!(hiki_ffi::hiki_api_version(), 1);

    let created = dispatch(
        r#"{"api":"hiki","version":1,"id":"f1","op":{"op":"project_create","name":"FFI Demo","kind":"application","root":"/work/ffi"}}"#,
    );
    assert_eq!(created["status"], "ok");
    assert_eq!(created["result"]["project"]["id"], "ffi-demo");

    let listed = dispatch(r#"{"api":"hiki","version":1,"id":"f2","op":{"op":"project_list"}}"#);
    assert_eq!(listed["result"]["projects"].as_array().unwrap().len(), 1);

    let rejected = dispatch(
        r#"{"api":"hiki","version":1,"id":"f3","op":{"op":"project_get","project_id":"missing"}}"#,
    );
    assert_eq!(rejected["status"], "error");
    assert_eq!(rejected["error"]["code"], "project_not_found");
}
