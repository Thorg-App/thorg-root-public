---
spec: "com.asgard.core.extensions.CollectionExtensionsKtTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- onlyOneOrThrow
  - [PASS] should return the only element in a collection
  - [PASS] should throw an exception if the collection has more than one element
  - [PASS] should throw an exception if the collection is empty
- safeZip
  - [PASS] should throw when sizes are mismatched
  - [PASS] should zip two collections of the same size
- splitIntoChunks()
  - [PASS] should handle an empty list and return an empty list of chunks
  - [PASS] should handle where there arent enough source element to fill all chunks returning emmpyt lists
  - [PASS] should return a single chunk when number of chunks is 1
  - [PASS] should return the same list with each element as a chunk when number of chunks equals list size
  - [PASS] should split a list into approximately equal chunks when size is not divisible
  - [PASS] should split a list into the specified number of chunks when size is divisible
  - [PASS] should throw an IllegalArgumentException if chunks is less than or equal to 0
