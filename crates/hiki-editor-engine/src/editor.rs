use std::collections::BTreeMap;

use hiki_core::{Error, Result};

use crate::text::Edit;
use crate::Document;

/// Snapshot returned when a document is opened.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DocumentSnapshot {
    pub id: String,
    pub text: String,
    pub revision: u64,
}

/// Registry of open documents.
#[derive(Debug, Default)]
pub struct Editor {
    documents: BTreeMap<String, Document>,
}

impl Editor {
    /// Creates an empty editor.
    #[must_use]
    pub fn new() -> Self {
        Self::default()
    }

    /// Opens a document. Opening an existing document is idempotent and keeps its text.
    pub fn open(&mut self, id: impl Into<String>, text: impl Into<String>) -> u64 {
        let id = id.into();
        let document = self
            .documents
            .entry(id.clone())
            .or_insert_with(|| Document::new(text));
        document.revision()
    }

    /// Returns a snapshot of an open document.
    ///
    /// # Errors
    ///
    /// Returns [`Error::DocumentNotFound`] when the document is not open.
    pub fn snapshot(&self, id: &str) -> Result<DocumentSnapshot> {
        let document = self
            .documents
            .get(id)
            .ok_or_else(|| Error::DocumentNotFound(id.to_owned()))?;
        Ok(DocumentSnapshot {
            id: id.to_owned(),
            text: document.text().to_owned(),
            revision: document.revision(),
        })
    }

    /// Applies edits to an open document.
    ///
    /// # Errors
    ///
    /// Returns [`Error::DocumentNotFound`] when the document is not open, or the error from
    /// [`Document::apply`].
    pub fn apply(&mut self, id: &str, expected_revision: u64, edits: &[Edit]) -> Result<u64> {
        self.documents
            .get_mut(id)
            .ok_or_else(|| Error::DocumentNotFound(id.to_owned()))?
            .apply(expected_revision, edits)
    }

    /// Undoes the last edit of an open document.
    ///
    /// # Errors
    ///
    /// Returns [`Error::DocumentNotFound`] when the document is not open, or the error from
    /// [`Document::undo`].
    pub fn undo(&mut self, id: &str) -> Result<u64> {
        self.documents
            .get_mut(id)
            .ok_or_else(|| Error::DocumentNotFound(id.to_owned()))?
            .undo()
    }

    /// Redoes the last undone edit of an open document.
    ///
    /// # Errors
    ///
    /// Returns [`Error::DocumentNotFound`] when the document is not open, or the error from
    /// [`Document::redo`].
    pub fn redo(&mut self, id: &str) -> Result<u64> {
        self.documents
            .get_mut(id)
            .ok_or_else(|| Error::DocumentNotFound(id.to_owned()))?
            .redo()
    }

    /// Number of open documents.
    #[must_use]
    pub fn len(&self) -> usize {
        self.documents.len()
    }

    /// Whether no document is open.
    #[must_use]
    pub fn is_empty(&self) -> bool {
        self.documents.is_empty()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn opens_idempotently() {
        let mut editor = Editor::new();
        assert_eq!(editor.open("doc", "text"), 0);
        editor
            .apply("doc", 0, &[crate::Edit::on_line(0, 0, 0, "new ")])
            .unwrap();
        assert_eq!(editor.open("doc", "ignored"), 1);
        assert_eq!(editor.snapshot("doc").unwrap().text, "new text");
    }

    #[test]
    fn reports_unknown_document() {
        let mut editor = Editor::new();
        assert!(matches!(
            editor.snapshot("missing"),
            Err(Error::DocumentNotFound(_))
        ));
        assert!(matches!(
            editor.apply("missing", 0, &[]),
            Err(Error::DocumentNotFound(_))
        ));
        assert!(matches!(
            editor.undo("missing"),
            Err(Error::DocumentNotFound(_))
        ));
    }

    #[test]
    fn counts_documents() {
        let mut editor = Editor::new();
        assert!(editor.is_empty());
        editor.open("a", "");
        editor.open("b", "");
        assert_eq!(editor.len(), 2);
    }
}
