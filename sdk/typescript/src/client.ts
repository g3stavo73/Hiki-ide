import type {
  Capabilities,
  DocumentPayload,
  Edit,
  ErrorCode,
  ExtensionInstallation,
  Operation,
  Project,
  ProjectKind,
  RequestEnvelope,
  ResponseEnvelope,
} from './types.js';
import type { Transport } from './transport.js';

/** Error raised when the platform rejects an operation or the envelope is invalid. */
export class HikiError extends Error {
  readonly code: ErrorCode;

  constructor(code: ErrorCode, message: string) {
    super(message);
    this.name = 'HikiError';
    this.code = code;
  }
}

export interface CreateProjectInput {
  readonly name: string;
  readonly root: string;
  readonly kind?: ProjectKind;
}

/** Client for the Hiki API. */
export class HikiClient {
  readonly #transport: Transport;
  #nextId = 1;

  constructor(transport: Transport) {
    this.#transport = transport;
  }

  /** Sends one operation and returns its result payload. */
  async request<T>(operation: Operation): Promise<T> {
    const envelope: RequestEnvelope = {
      api: 'hiki',
      version: 1,
      id: `ts-${this.#nextId}`,
      op: operation,
    };
    this.#nextId += 1;

    const raw = await this.#transport.send(JSON.stringify(envelope));
    let response: ResponseEnvelope;
    try {
      response = JSON.parse(raw) as ResponseEnvelope;
    } catch (error) {
      throw new HikiError('protocol_error', `malformed response: ${String(error)}`);
    }

    if (response.api !== 'hiki' || response.version !== 1) {
      throw new HikiError(
        'protocol_error',
        `unexpected envelope: api ${response.api}, version ${String(response.version)}`,
      );
    }

    if (response.status === 'error') {
      throw new HikiError(response.error.code, response.error.message);
    }

    return response.result as T;
  }

  /** Reports API capabilities and registered engines. */
  capabilities(): Promise<Capabilities> {
    return this.request<Capabilities>({ op: 'system_capabilities' });
  }

  /** Creates a project and returns it. */
  async createProject(input: CreateProjectInput): Promise<Project> {
    const result = await this.request<{ project: Project }>({
      op: 'project_create',
      name: input.name,
      kind: input.kind ?? 'application',
      root: input.root,
    });
    return result.project;
  }

  /** Lists projects. */
  async listProjects(): Promise<readonly Project[]> {
    const result = await this.request<{ projects: Project[] }>({ op: 'project_list' });
    return result.projects;
  }

  /** Opens a document and returns its text and revision. */
  async openDocument(projectId: string, path: string): Promise<DocumentPayload> {
    const result = await this.request<{ document: DocumentPayload }>({
      op: 'document_open',
      project_id: projectId,
      path,
    });
    return result.document;
  }

  /** Applies edits to a document and returns the new revision. */
  async applyEdits(documentId: string, revision: number, edits: readonly Edit[]): Promise<number> {
    const result = await this.request<{ revision: number }>({
      op: 'document_apply_edits',
      document_id: documentId,
      revision,
      edits,
    });
    return result.revision;
  }

  /** Installs an extension from its manifest. */
  installExtension(manifest: unknown): Promise<ExtensionInstallation> {
    return this.request<ExtensionInstallation>({ op: 'extension_install', manifest });
  }
}
