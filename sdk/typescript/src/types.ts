/** Kind of project a workspace root represents. */
export type ProjectKind = 'application' | 'library' | 'workspace' | 'other';

export interface Workspace {
  readonly id: string;
  readonly name: string;
  readonly folders: readonly string[];
}

export interface Project {
  readonly id: string;
  readonly name: string;
  readonly kind: ProjectKind;
  readonly root: string;
  readonly workspaces: readonly Workspace[];
}

/** Zero-based line and UTF-16 column. */
export interface Position {
  readonly line: number;
  readonly column: number;
}

/** Half-open range in a document. */
export interface Range {
  readonly start: Position;
  readonly end: Position;
}

export interface Edit {
  readonly range: Range;
  readonly text: string;
}

export interface DocumentPayload {
  readonly id: string;
  readonly text: string;
  readonly revision: number;
}

export interface EngineDescriptor {
  readonly id: string;
  readonly name: string;
  readonly version: string;
  readonly capabilities: readonly string[];
}

export interface EngineHealth {
  readonly healthy: boolean;
  readonly detail?: string | null;
}

export interface Capabilities {
  readonly api_version: number;
  readonly host_version: string;
  readonly engines: readonly EngineDescriptor[];
  readonly health: Readonly<Record<string, EngineHealth>>;
}

export interface ExtensionInstallation {
  readonly extension: {
    readonly id: string;
    readonly version: string;
    readonly status: 'installed' | 'already_installed';
  };
}

/** Stable error codes of the public contract. */
export type ErrorCode =
  | 'protocol_error'
  | 'unsupported_operation'
  | 'invalid_id'
  | 'invalid_name'
  | 'project_not_found'
  | 'project_exists'
  | 'document_not_found'
  | 'stale_revision'
  | 'invalid_range'
  | 'invalid_manifest'
  | 'incompatible_extension'
  | 'no_history'
  | 'internal_error';

export interface ApiError {
  readonly code: ErrorCode;
  readonly message: string;
}

/** Operations of the v1 contract. */
export type Operation =
  | { readonly op: 'system_capabilities' }
  | {
      readonly op: 'project_create';
      readonly name: string;
      readonly kind: ProjectKind;
      readonly root: string;
    }
  | { readonly op: 'project_list' }
  | { readonly op: 'project_get'; readonly project_id: string }
  | { readonly op: 'document_open'; readonly project_id: string; readonly path: string }
  | {
      readonly op: 'document_apply_edits';
      readonly document_id: string;
      readonly revision: number;
      readonly edits: readonly Edit[];
    }
  | { readonly op: 'extension_install'; readonly manifest: unknown };

export interface RequestEnvelope {
  readonly api: 'hiki';
  readonly version: 1;
  readonly id: string;
  readonly op: Operation;
}

export type ResponseEnvelope =
  | {
      readonly api: string;
      readonly version: number;
      readonly id: string;
      readonly status: 'ok';
      readonly result: unknown;
    }
  | {
      readonly api: string;
      readonly version: number;
      readonly id: string;
      readonly status: 'error';
      readonly error: ApiError;
    };
