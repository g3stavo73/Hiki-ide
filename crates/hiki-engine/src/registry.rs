use std::collections::BTreeMap;
use std::sync::Arc;

use serde::Serialize;
use thiserror::Error;

/// Static metadata reported for an engine.
#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct EngineDescriptor {
    pub id: String,
    pub name: String,
    pub version: String,
    pub capabilities: Vec<String>,
}

/// Runtime health of an engine.
#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct Health {
    pub healthy: bool,
    pub detail: Option<String>,
}

impl Health {
    /// A healthy engine with no detail.
    #[must_use]
    pub fn healthy() -> Self {
        Self {
            healthy: true,
            detail: None,
        }
    }

    /// An unhealthy engine with an explanation.
    #[must_use]
    pub fn unhealthy(detail: impl Into<String>) -> Self {
        Self {
            healthy: false,
            detail: Some(detail.into()),
        }
    }
}

/// Behaviour required from a registered engine.
pub trait Engine: Send + Sync {
    /// Static metadata.
    fn descriptor(&self) -> EngineDescriptor;

    /// Current health. Engines without internal state are always healthy.
    fn health(&self) -> Health {
        Health::healthy()
    }
}

/// An engine that only reports a descriptor.
#[derive(Debug, Clone)]
pub struct DescriptorEngine {
    descriptor: EngineDescriptor,
}

impl DescriptorEngine {
    /// Creates a descriptor-only engine.
    #[must_use]
    pub fn new(descriptor: EngineDescriptor) -> Self {
        Self { descriptor }
    }
}

impl Engine for DescriptorEngine {
    fn descriptor(&self) -> EngineDescriptor {
        self.descriptor.clone()
    }
}

/// Errors raised by the registry.
#[derive(Debug, Clone, PartialEq, Eq, Error)]
pub enum EngineError {
    #[error("engine already registered: {0}")]
    Duplicate(String),
    #[error("engine not found: {0}")]
    NotFound(String),
}

/// Registry of engines, ordered by identifier.
#[derive(Default)]
pub struct EngineRegistry {
    engines: BTreeMap<String, Arc<dyn Engine>>,
}

impl std::fmt::Debug for EngineRegistry {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.debug_struct("EngineRegistry")
            .field("engines", &self.engines.keys().collect::<Vec<_>>())
            .finish()
    }
}

impl EngineRegistry {
    /// Creates an empty registry.
    #[must_use]
    pub fn new() -> Self {
        Self::default()
    }

    /// Registers an engine.
    ///
    /// # Errors
    ///
    /// Returns [`EngineError::Duplicate`] when an engine with the same id is already registered.
    pub fn register(&mut self, engine: Arc<dyn Engine>) -> Result<(), EngineError> {
        let id = engine.descriptor().id;
        if self.engines.contains_key(&id) {
            return Err(EngineError::Duplicate(id));
        }
        self.engines.insert(id, engine);
        Ok(())
    }

    /// Looks up an engine by identifier.
    #[must_use]
    pub fn get(&self, id: &str) -> Option<Arc<dyn Engine>> {
        self.engines.get(id).cloned()
    }

    /// Returns every descriptor, sorted by engine id.
    #[must_use]
    pub fn descriptors(&self) -> Vec<EngineDescriptor> {
        self.engines
            .values()
            .map(|engine| engine.descriptor())
            .collect()
    }

    /// Returns health for every engine, sorted by engine id.
    #[must_use]
    pub fn health(&self) -> BTreeMap<String, Health> {
        self.engines
            .iter()
            .map(|(id, engine)| (id.clone(), engine.health()))
            .collect()
    }

    /// Number of registered engines.
    #[must_use]
    pub fn len(&self) -> usize {
        self.engines.len()
    }

    /// Whether no engine is registered.
    #[must_use]
    pub fn is_empty(&self) -> bool {
        self.engines.is_empty()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn engine(id: &str) -> Arc<dyn Engine> {
        Arc::new(DescriptorEngine::new(EngineDescriptor {
            id: id.to_owned(),
            name: id.to_owned(),
            version: "0.1.0".to_owned(),
            capabilities: vec![format!("{id}.run")],
        }))
    }

    #[test]
    fn registers_and_looks_up() {
        let mut registry = EngineRegistry::new();
        registry.register(engine("editor")).unwrap();
        assert!(registry.get("editor").is_some());
        assert_eq!(registry.len(), 1);
        assert!(!registry.is_empty());
    }

    #[test]
    fn rejects_duplicates() {
        let mut registry = EngineRegistry::new();
        registry.register(engine("editor")).unwrap();
        assert_eq!(
            registry.register(engine("editor")),
            Err(EngineError::Duplicate("editor".to_owned()))
        );
    }

    #[test]
    fn lists_descriptors_sorted() {
        let mut registry = EngineRegistry::new();
        registry.register(engine("zeta")).unwrap();
        registry.register(engine("alpha")).unwrap();
        let ids: Vec<String> = registry
            .descriptors()
            .into_iter()
            .map(|descriptor| descriptor.id)
            .collect();
        assert_eq!(ids, ["alpha", "zeta"]);
        assert_eq!(registry.health().len(), 2);
    }

    #[test]
    fn reports_health() {
        let mut registry = EngineRegistry::new();
        registry.register(engine("editor")).unwrap();
        let health = registry.health();
        assert!(health["editor"].healthy);
    }
}
