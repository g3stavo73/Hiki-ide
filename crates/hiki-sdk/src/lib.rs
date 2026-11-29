//! Hiki SDK for Rust: an ergonomic client over the public Hiki API.
//!
//! The client is transport-agnostic. Use [`InProcessTransport`] inside the platform, or implement
//! [`Transport`] to carry the same JSON envelopes over the C ABI, a socket or any future channel.

mod client;
mod error;
mod transport;

pub use client::HikiClient;
pub use error::SdkError;
pub use transport::{InProcessTransport, Transport};

pub use hiki_api::{ApiEdit, ApiPosition, ApiRange, ErrorCode, Operation};
pub use hiki_core::{Project, ProjectKind};
