/**
 * Encodes and decodes strings using Base64URL format (RFC 4648 Section 5).
 *
 * Uses URL-safe alphabet (- and _ instead of + and /) without padding.
 * Produces identical output to the Kotlin implementation.
 */
export class AsgardBase64UrlEncoder {
    static encode(input: string): string {
        const bytes = new TextEncoder().encode(input);
        const binary = String.fromCharCode(...bytes);
        return btoa(binary)
            .replace(/\+/g, '-')
            .replace(/\//g, '_')
            .replace(/=/g, '');
    }

    static decode(encoded: string): string {
        const padded = encoded + '==='.slice(0, (4 - encoded.length % 4) % 4);
        const binary = atob(padded.replace(/-/g, '+').replace(/_/g, '/'));
        const bytes = Uint8Array.from(binary, c => c.charCodeAt(0));
        return new TextDecoder().decode(bytes);
    }
}
