use hiki_core::{Error, Result};

/// A position in a document.
///
/// Lines are zero-based. Columns count UTF-16 code units, matching Android's text model, so the
/// application never needs its own conversion.
#[derive(Debug, Clone, Copy, Default, PartialEq, Eq, PartialOrd, Ord)]
pub struct Position {
    pub line: u32,
    pub column: u32,
}

impl Position {
    /// Creates a position.
    #[must_use]
    pub const fn new(line: u32, column: u32) -> Self {
        Self { line, column }
    }
}

/// A half-open range in a document.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Range {
    pub start: Position,
    pub end: Position,
}

impl Range {
    /// Creates a range.
    #[must_use]
    pub const fn new(start: Position, end: Position) -> Self {
        Self { start, end }
    }

    /// Returns `true` when the range contains no characters.
    #[must_use]
    pub fn is_empty(&self) -> bool {
        self.start == self.end
    }
}

/// A replacement of a range with new text.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Edit {
    pub range: Range,
    pub text: String,
}

impl Edit {
    /// Creates an edit.
    #[must_use]
    pub fn new(range: Range, text: impl Into<String>) -> Self {
        Self {
            range,
            text: text.into(),
        }
    }

    /// Replaces `start..end` of a single line.
    #[must_use]
    pub fn on_line(line: u32, start_column: u32, end_column: u32, text: impl Into<String>) -> Self {
        Self::new(
            Range::new(
                Position::new(line, start_column),
                Position::new(line, end_column),
            ),
            text,
        )
    }
}

/// Converts a position into a byte offset in `text`.
pub(crate) fn offset_of(text: &str, position: Position) -> Result<usize> {
    let mut line_start = 0;
    for _ in 0..position.line {
        match text[line_start..].find('\n') {
            Some(index) => line_start += index + 1,
            None => {
                return Err(Error::InvalidRange(format!(
                    "line {} is outside the document",
                    position.line
                )))
            }
        }
    }

    let line_end = text[line_start..]
        .find('\n')
        .map_or(text.len(), |index| line_start + index);
    let target = position.column as usize;
    let mut units = 0;
    for (byte_index, character) in text[line_start..line_end].char_indices() {
        if units == target {
            return Ok(line_start + byte_index);
        }
        units += character.len_utf16();
        if units > target {
            return Err(Error::InvalidRange(
                "column splits a UTF-16 surrogate pair".to_owned(),
            ));
        }
    }
    if units == target {
        Ok(line_end)
    } else {
        Err(Error::InvalidRange(format!(
            "column {} is outside line {}",
            position.column, position.line
        )))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resolves_ascii_positions() {
        let text = "abc\ndef";
        assert_eq!(offset_of(text, Position::new(0, 0)).unwrap(), 0);
        assert_eq!(offset_of(text, Position::new(0, 2)).unwrap(), 2);
        assert_eq!(offset_of(text, Position::new(1, 0)).unwrap(), 4);
        assert_eq!(offset_of(text, Position::new(1, 3)).unwrap(), 7);
    }

    #[test]
    fn resolves_after_trailing_newline() {
        assert_eq!(offset_of("a\n", Position::new(1, 0)).unwrap(), 2);
    }

    #[test]
    fn handles_utf16_columns() {
        let text = "a😀b";
        assert_eq!(offset_of(text, Position::new(0, 0)).unwrap(), 0);
        assert_eq!(offset_of(text, Position::new(0, 1)).unwrap(), 1);
        assert_eq!(offset_of(text, Position::new(0, 3)).unwrap(), 5);
        assert_eq!(offset_of(text, Position::new(0, 4)).unwrap(), 6);
    }

    #[test]
    fn rejects_split_surrogate_pair() {
        assert!(offset_of("a😀b", Position::new(0, 2)).is_err());
    }

    #[test]
    fn rejects_out_of_bounds() {
        assert!(offset_of("abc", Position::new(0, 9)).is_err());
        assert!(offset_of("abc", Position::new(4, 0)).is_err());
    }
}
