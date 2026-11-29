//! Hiki Core: the domain model and shared primitives of Hiki IDE.
//!
//! This crate has no I/O, no platform dependencies and no knowledge of engines or transports.
//! Everything here is safe to send across the Hiki API boundary.

mod error;
mod ids;
mod project;

pub use error::{Error, Result};
pub use ids::{ProjectId, WorkspaceId};
pub use project::{Project, ProjectKind, Workspace};

/// Major version of the Hiki API contract this core implements.
pub const API_VERSION: &str = "1.0.0";
