use serde::{Deserialize, Serialize};

use crate::{Error, ProjectId, Result, WorkspaceId};

const MAX_NAME_LEN: usize = 128;

/// Kind of project a workspace root represents.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum ProjectKind {
    /// An application with a runnable entry point.
    Application,
    /// A reusable library.
    Library,
    /// A multi-project workspace.
    Workspace,
    /// Anything that does not fit the other kinds.
    Other,
}

/// Named collection of folders inside a project.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Workspace {
    pub id: WorkspaceId,
    pub name: String,
    pub folders: Vec<String>,
}

impl Workspace {
    /// Creates a workspace with no folders.
    pub fn new(name: impl Into<String>) -> Result<Self> {
        let name = normalise_name(&name.into())?;
        let id = WorkspaceId::new(slug(&name))?;
        Ok(Self {
            id,
            name,
            folders: Vec::new(),
        })
    }

    /// Adds a folder path, rejecting duplicates and empty paths.
    pub fn add_folder(&mut self, folder: impl Into<String>) -> Result<()> {
        let folder = folder.into();
        if folder.trim().is_empty() {
            return Err(Error::InvalidName("folder path is empty".to_owned()));
        }
        if self.folders.iter().any(|existing| existing == &folder) {
            return Ok(());
        }
        self.folders.push(folder);
        Ok(())
    }
}

/// A Hiki project: the unit the application opens and the API manages.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Project {
    pub id: ProjectId,
    pub name: String,
    pub kind: ProjectKind,
    pub root: String,
    pub workspaces: Vec<Workspace>,
}

impl Project {
    /// Creates a project. The identifier is derived from the name and is stable for that name.
    pub fn new(
        name: impl Into<String>,
        kind: ProjectKind,
        root: impl Into<String>,
    ) -> Result<Self> {
        let name = normalise_name(&name.into())?;
        let root = root.into();
        if root.trim().is_empty() {
            return Err(Error::InvalidName("project root is empty".to_owned()));
        }
        let id = ProjectId::new(slug(&name))?;
        Ok(Self {
            id,
            name,
            kind,
            root,
            workspaces: Vec::new(),
        })
    }

    /// Adds a workspace, rejecting duplicate identifiers.
    pub fn add_workspace(&mut self, workspace: Workspace) -> Result<()> {
        if self
            .workspaces
            .iter()
            .any(|existing| existing.id == workspace.id)
        {
            return Err(Error::InvalidId(workspace.id.to_string()));
        }
        self.workspaces.push(workspace);
        Ok(())
    }
}

fn normalise_name(name: &str) -> Result<String> {
    let trimmed = name.trim();
    if trimmed.is_empty() {
        return Err(Error::InvalidName("name is empty".to_owned()));
    }
    if trimmed.chars().count() > MAX_NAME_LEN {
        return Err(Error::InvalidName("name is too long".to_owned()));
    }
    Ok(trimmed.to_owned())
}

fn slug(name: &str) -> String {
    let mut slug = String::with_capacity(name.len());
    let mut last_was_dash = false;
    for c in name.chars().flat_map(char::to_lowercase) {
        if c.is_ascii_alphanumeric() {
            slug.push(c);
            last_was_dash = false;
        } else if !last_was_dash && !slug.is_empty() {
            slug.push('-');
            last_was_dash = true;
        }
    }
    while slug.ends_with('-') {
        slug.pop();
    }
    if slug.is_empty() {
        "project".to_owned()
    } else {
        slug
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn derives_stable_id_from_name() {
        let project = Project::new("My Hiki App!", ProjectKind::Application, "/work").unwrap();
        assert_eq!(project.id.as_str(), "my-hiki-app");
        assert_eq!(project.name, "My Hiki App!");
    }

    #[test]
    fn falls_back_to_default_slug() {
        let project = Project::new("///", ProjectKind::Other, "/work").unwrap();
        assert_eq!(project.id.as_str(), "project");
    }

    #[test]
    fn rejects_empty_name_and_root() {
        assert!(Project::new("  ", ProjectKind::Other, "/work").is_err());
        assert!(Project::new("app", ProjectKind::Other, "").is_err());
    }

    #[test]
    fn rejects_duplicate_workspaces() {
        let mut project = Project::new("app", ProjectKind::Application, "/work").unwrap();
        project
            .add_workspace(Workspace::new("core").unwrap())
            .unwrap();
        assert!(project
            .add_workspace(Workspace::new("core").unwrap())
            .is_err());
    }

    #[test]
    fn workspace_deduplicates_folders() {
        let mut workspace = Workspace::new("core").unwrap();
        workspace.add_folder("src").unwrap();
        workspace.add_folder("src").unwrap();
        assert_eq!(workspace.folders, ["src"]);
        assert!(workspace.add_folder("  ").is_err());
    }
}
