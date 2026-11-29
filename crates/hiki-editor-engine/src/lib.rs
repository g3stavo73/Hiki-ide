//! Hiki Editor Engine: UI-agnostic document state.
//!
//! The engine owns text buffers, revisions, edits and bounded undo/redo history. It knows nothing
//! about Android, rendering or syntax highlighting.

mod document;
mod editor;
mod text;

pub use document::Document;
pub use editor::{DocumentSnapshot, Editor};
pub use text::{Edit, Position, Range};

/// Maximum number of undo snapshots kept per document.
pub const HISTORY_LIMIT: usize = 100;
