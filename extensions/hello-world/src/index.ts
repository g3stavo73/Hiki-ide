/** Surface provided by the Hiki extension host. */
export interface ExtensionHost {
  readonly apiVersion: string;
  registerCommand(id: string, run: () => void): void;
}

/** Registers the extension's commands. Called by the host after permission checks. */
export function activate(host: ExtensionHost): void {
  host.registerCommand('hello-world.greet', () => {
    console.log('Hello from a Hiki extension');
  });
}
