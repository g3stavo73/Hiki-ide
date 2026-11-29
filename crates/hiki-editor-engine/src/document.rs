use hiki_core::{Error, Result};

use crate::text::{offset_of, Edit};
use crate::HISTORY_LIMIT;

/// A single text buffer with revisions and bounded undo/redo history.
#[derive(Debug, Clone)]
pub struct Document {
    text: String,
    revision: u64,
    undo: Vec<String>,
    redo: Vec<String>,
}

impl Document {
    /// Creates a document at revision zero.
    #[must_use]
    pub fn new(text: impl Into<String>) -> Self {
        Self {
            text: text.into(),
            revision: 0,
            undo: Vec::new(),
            redo: Vec::new(),
        }
    }

    /// Current text.
    #[must_use]
    pub fn text(&self) -> &str {
        &self.text
    }

    /// Current revision.
    #[must_use]
    pub fn revision(&self) -> u64 {
        self.revision
    }

    /// Whether an undo step is available.
    #[must_use]
    pub fn can_undo(&self) -> bool {
        !self.undo.is_empty()
    }

    /// Whether a redo step is available.
    #[must_use]
    pub fn can_redo(&self) -> bool {
        !self.redo.is_empty()
    }

    /// Applies a batch of edits atomically.
    ///
    /// Edits are applied in order and each range is resolved against the text produced by the
    /// previous edit. If any edit fails, the document is left untouched.
    ///
    /// # Errors
    ///
    /// Returns [`Error::StaleRevision`] when `expected_revision` is not the current revision and
    /// [`Error::InvalidRange`] when a range is invalid.
    pub fn apply(&mut self, expected_revision: u64, edits: &[Edit]) -> Result<u64> {
        if expected_revision != self.revision {
            return Err(Error::StaleRevision {
                expected: self.revision,
                actual: expected_revision,
            });
        }
        if edits.is_empty() {
            return Ok(self.revision);
        }

        let mut working = self.text.clone();
        for edit in edits {
            let start = offset_of(&working, edit.range.start)?;
            let end = offset_of(&working, edit.range.end)?;
            if start > end {
                return Err(Error::InvalidRange(
                    "range start is after range end".to_owned(),
                ));
            }
            working.replace_range(start..end, &edit.text);
        }

        self.push_undo(self.text.clone());
        self.text = working;
        self.redo.clear();
        self.revision += 1;
        Ok(self.revision)
    }

    /// Restores the previous text.
    ///
    /// # Errors
    ///
    /// Returns [`Error::NoHistory`] when there is nothing to undo.
    pub fn undo(&mut self) -> Result<u64> {
        let previous = self.undo.pop().ok_or(Error::NoHistory("undo"))?;
        self.redo.push(std::mem::replace(&mut self.text, previous));
        self.revision += 1;
        Ok(self.revision)
    }

    /// Reapplies the most recently undone text.
    ///
    /// # Errors
    ///
    /// Returns [`Error::NoHistory`] when there is nothing to redo.
    pub fn redo(&mut self) -> Result<u64> {
        let next = self.redo.pop().ok_or(Error::NoHistory("redo"))?;
        let previous = std::mem::replace(&mut self.text, next);
        self.push_undo(previous);
        self.revision += 1;
        Ok(self.revision)
    }

    fn push_undo(&mut self, snapshot: String) {
        if self.undo.len() == HISTORY_LIMIT {
            self.undo.remove(0);
        }
        self.undo.push(snapshot);
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::text::{Edit, Position, Range};

    fn doc() -> Document {
        Document::new("hello world")
    }

    #[test]
    fn inserts_text() {
        let mut document = doc();
        let revision = document.apply(0, &[Edit::on_line(0, 5, 5, ",")]).unwrap();
        assert_eq!(document.text(), "hello, world");
        assert_eq!(revision, 1);
    }

    #[test]
    fn deletes_text() {
        let mut document = doc();
        document.apply(0, &[Edit::on_line(0, 0, 6, "")]).unwrap();
        assert_eq!(document.text(), "world");
    }

    #[test]
    fn applies_batch_in_order() {
        let mut document = Document::new("abc");
        let edits = [Edit::on_line(0, 0, 0, "1"), Edit::on_line(0, 4, 4, "2")];
        document.apply(0, &edits).unwrap();
        assert_eq!(document.text(), "1abc2");
    }

    #[test]
    fn rejects_stale_revision_without_mutating() {
        let mut document = doc();
        let error = document
            .apply(7, &[Edit::on_line(0, 0, 0, "x")])
            .unwrap_err();
        assert!(matches!(
            error,
            Error::StaleRevision {
                expected: 0,
                actual: 7
            }
        ));
        assert_eq!(document.text(), "hello world");
        assert_eq!(document.revision(), 0);
    }

    #[test]
    fn rejects_invalid_edit_atomically() {
        let mut document = doc();
        let edits = [Edit::on_line(0, 0, 0, "x"), Edit::on_line(0, 99, 100, "y")];
        assert!(document.apply(0, &edits).is_err());
        assert_eq!(document.text(), "hello world");
        assert!(!document.can_undo());
    }

    #[test]
    fn undoes_and_redoes() {
        let mut document = doc();
        document
            .apply(0, &[Edit::on_line(0, 0, 5, "goodbye")])
            .unwrap();
        assert_eq!(document.text(), "goodbye world");

        document.undo().unwrap();
        assert_eq!(document.text(), "hello world");
        assert!(!document.can_undo());
        assert!(document.can_redo());

        document.redo().unwrap();
        assert_eq!(document.text(), "goodbye world");
        assert!(!document.can_redo());
    }

    #[test]
    fn reports_missing_history() {
        let mut document = doc();
        assert!(matches!(document.undo(), Err(Error::NoHistory("undo"))));
        assert!(matches!(document.redo(), Err(Error::NoHistory("redo"))));
    }

    #[test]
    fn new_edit_clears_redo() {
        let mut document = doc();
        document.apply(0, &[Edit::on_line(0, 0, 0, "a")]).unwrap();
        document.undo().unwrap();
        assert!(document.can_redo());
        document
            .apply(document.revision(), &[Edit::on_line(0, 0, 0, "b")])
            .unwrap();
        assert!(!document.can_redo());
    }

    #[test]
    fn handles_multiline_and_unicode() {
        let mut document = Document::new("a😀\nsecond");
        let range = Range::new(Position::new(1, 0), Position::new(1, 6));
        document.apply(0, &[Edit::new(range, "SECOND")]).unwrap();
        assert_eq!(document.text(), "a😀\nSECOND");
    }

    #[test]
    fn empty_batch_is_a_noop() {
        let mut document = doc();
        assert_eq!(document.apply(0, &[]).unwrap(), 0);
        assert!(!document.can_undo());
    }
}
