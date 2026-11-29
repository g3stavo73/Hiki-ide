//! Hiki Engine: coordination, engine registry and the reference API host.
//!
//! [`Platform`] is the in-process implementation of [`hiki_api::Handler`] used by the native FFI,
//! the SDKs and integration tests. It owns project state and routes document and extension
//! operations to the corresponding engines.

mod platform;
mod registry;

pub use platform::Platform;
pub use registry::{
    DescriptorEngine, Engine, EngineDescriptor, EngineError, EngineRegistry, Health,
};
