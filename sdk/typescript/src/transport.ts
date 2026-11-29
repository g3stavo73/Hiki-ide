/** Carries serialized request envelopes to the platform and returns serialized responses. */
export interface Transport {
  send(request: string): Promise<string>;
}

/** POSTs envelopes as JSON to a Hiki API endpoint. */
export class HttpTransport implements Transport {
  readonly #endpoint: string;
  readonly #fetch: typeof fetch;

  constructor(endpoint: string, fetchImpl: typeof fetch = fetch) {
    this.#endpoint = endpoint;
    // Browsers reject an unbound `fetch` call ("Illegal invocation"), so bind it to the global.
    this.#fetch = fetchImpl.bind(globalThis);
  }

  async send(request: string): Promise<string> {
    const response = await this.#fetch(this.#endpoint, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: request,
    });
    if (!response.ok) {
      throw new Error(`Hiki transport failed with status ${response.status}`);
    }
    return response.text();
  }
}
