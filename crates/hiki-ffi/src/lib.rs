//! Stable C ABI for Hiki IDE.
//!
//! Hosts in C, C++ and Kotlin (through JNI) call [`hiki_dispatch`] with a JSON request and receive
//! a JSON response. The library owns every returned string; free it with [`hiki_string_free`].
//!
//! # Safety
//!
//! Every exported function is `unsafe` because it accepts raw pointers. Callers must follow the
//! contract documented on each function.

#![allow(unsafe_code)]

use std::ffi::{CStr, CString};
use std::os::raw::c_char;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::OnceLock;

use hiki_engine::Platform;

/// C ABI version. Incremented only for incompatible changes to the exported functions.
pub const ABI_VERSION: u32 = 1;

static PLATFORM: OnceLock<Platform> = OnceLock::new();

fn platform() -> &'static Platform {
    PLATFORM.get_or_init(Platform::new)
}

/// Returns the C ABI version.
#[no_mangle]
pub extern "C" fn hiki_abi_version() -> u32 {
    ABI_VERSION
}

/// Returns the Hiki API major version implemented by this library.
#[no_mangle]
pub extern "C" fn hiki_api_version() -> u32 {
    hiki_api::API_VERSION
}

/// Dispatches a JSON request and writes a newly allocated JSON response to `out_response`.
///
/// Returns `0` on success, `-1` for invalid arguments and `-2` if an internal panic was caught.
/// On success the caller owns `*out_response` and must release it with [`hiki_string_free`].
///
/// # Safety
///
/// `request` must be a valid NUL-terminated string or a null pointer. `out_response` must be a
/// valid writable pointer to a `char *` or a null pointer.
#[no_mangle]
pub unsafe extern "C" fn hiki_dispatch(
    request: *const c_char,
    out_response: *mut *mut c_char,
) -> i32 {
    if out_response.is_null() {
        return -1;
    }
    // SAFETY: the caller guarantees `out_response` is writable.
    unsafe { out_response.write(std::ptr::null_mut()) };

    let payload = if request.is_null() {
        Err("request pointer is null")
    } else {
        // SAFETY: the caller guarantees a NUL-terminated string.
        unsafe { CStr::from_ptr(request) }
            .to_str()
            .map_err(|_| "request is not valid UTF-8")
    };

    let result = catch_unwind(AssertUnwindSafe(|| match payload {
        Ok(json) => hiki_api::handle_json(platform(), json),
        Err(message) => protocol_error(message),
    }));

    match result {
        Ok(json) => match CString::new(json) {
            Ok(response) => {
                // SAFETY: `out_response` was validated above and is still writable.
                unsafe { out_response.write(response.into_raw()) };
                0
            }
            Err(_) => -1,
        },
        Err(_) => -2,
    }
}

/// Frees a string allocated by this library.
///
/// # Safety
///
/// `string` must be a pointer returned through `out_response` by [`hiki_dispatch`] and must not be
/// freed more than once. Passing null is allowed and does nothing.
#[no_mangle]
pub unsafe extern "C" fn hiki_string_free(string: *mut c_char) {
    if string.is_null() {
        return;
    }
    // SAFETY: the pointer was produced by `CString::into_raw` in this library.
    drop(unsafe { CString::from_raw(string) });
}

fn protocol_error(message: &str) -> String {
    serde_json::json!({
        "api": hiki_api::API_NAME,
        "version": hiki_api::API_VERSION,
        "id": "",
        "status": "error",
        "error": { "code": "protocol_error", "message": message },
    })
    .to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn call(request: &str) -> String {
        let input = CString::new(request).unwrap();
        let mut output: *mut c_char = std::ptr::null_mut();
        let status = unsafe { hiki_dispatch(input.as_ptr(), &raw mut output) };
        assert_eq!(status, 0);
        assert!(!output.is_null());
        let response = unsafe { CStr::from_ptr(output) }
            .to_str()
            .unwrap()
            .to_owned();
        unsafe { hiki_string_free(output) };
        response
    }

    #[test]
    fn reports_versions() {
        assert_eq!(hiki_abi_version(), ABI_VERSION);
        assert_eq!(hiki_api_version(), 1);
    }

    #[test]
    fn dispatches_project_list() {
        let response = call(r#"{"api":"hiki","version":1,"id":"f1","op":{"op":"project_list"}}"#);
        assert!(response.contains("\"status\":\"ok\""));
        assert!(response.contains("\"projects\":[]"));
    }

    #[test]
    fn rejects_null_request() {
        let mut output: *mut c_char = std::ptr::null_mut();
        let status = unsafe { hiki_dispatch(std::ptr::null(), &raw mut output) };
        assert_eq!(status, 0);
        let response = unsafe { CStr::from_ptr(output) }.to_str().unwrap();
        assert!(response.contains("protocol_error"));
        unsafe { hiki_string_free(output) };
    }

    #[test]
    fn rejects_null_output() {
        let request = CString::new("{}").unwrap();
        let status = unsafe { hiki_dispatch(request.as_ptr(), std::ptr::null_mut()) };
        assert_eq!(status, -1);
    }

    #[test]
    fn rejects_malformed_json() {
        let response = call("{not json");
        assert!(response.contains("protocol_error"));
    }

    #[test]
    fn freeing_null_is_safe() {
        unsafe { hiki_string_free(std::ptr::null_mut()) };
    }
}
