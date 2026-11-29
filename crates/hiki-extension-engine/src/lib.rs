//! Hiki Extension Engine: extension identity, permissions and host compatibility.
//!
//! This crate defines *what* an extension is allowed to do and *whether* it can run on a host.
//! Execution and sandboxing are deliberately outside its scope.

mod engine;
mod manifest;
mod version;

pub use engine::{ExtensionEngine, InstallOutcome, InstalledExtension};
pub use manifest::{ApiRange, EntryKind, EntryPoint, Manifest, Permission};
pub use version::Version;
