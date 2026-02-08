import { describe, it, expect } from 'vitest';
import { AsgardBase64UrlEncoder } from './AsgardBase64UrlEncoder';
import { com } from '@thorg/kotlin-core-shared';

// Import test vectors from Kotlin/JS module (single source of truth)
const testVectors = com.asgard.core.shared.encoding.AsgardBase64UrlSpec.testVectors;

describe('AsgardBase64UrlEncoder', () => {
    describe('encode', () => {
        testVectors.asJsReadonlyArrayView().forEach((vector) => {
            const vectorArray = vector.asJsReadonlyArrayView();
            const input = vectorArray[0];
            const expectedBase64Url = vectorArray[1];
            it(`encodes [${input}] to [${expectedBase64Url}]`, () => {
                // WHEN
                const result = AsgardBase64UrlEncoder.encode(input);

                // THEN
                expect(result).toBe(expectedBase64Url);
            });
        });
    });

    describe('decode', () => {
        testVectors.asJsReadonlyArrayView().forEach((vector) => {
            const vectorArray = vector.asJsReadonlyArrayView();
            const input = vectorArray[0];
            const expectedBase64Url = vectorArray[1];
            it(`decodes [${expectedBase64Url}] back to [${input}]`, () => {
                // WHEN
                const result = AsgardBase64UrlEncoder.decode(expectedBase64Url);

                // THEN
                expect(result).toBe(input);
            });
        });
    });

    describe('round-trip', () => {
        testVectors.asJsReadonlyArrayView().forEach((vector) => {
            const vectorArray = vector.asJsReadonlyArrayView();
            const input = vectorArray[0];
            it(`round-trips [${input}]`, () => {
                // WHEN
                const encoded = AsgardBase64UrlEncoder.encode(input);
                const decoded = AsgardBase64UrlEncoder.decode(encoded);

                // THEN
                expect(decoded).toBe(input);
            });
        });
    });
});
