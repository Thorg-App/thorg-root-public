package com.asgard.core.util.hash

/**
 * [MD5 hash note](http://www.glassthought.com/notes/8fxlecu04jz28b8jy0ijzka)
 *
 * See benchmark on md5 [Md5 Murmur3 Sha256 for Long Strings](thorg://notes/g1djlu814vms8q2c1udgld5)
 * ```*/
@Deprecated("Avoid MD5, use murmur3-128 for fast deduplication, use Sha-256 for cryptographic")
expect fun String.toMd5Hash(): String

@Deprecated("Avoid MD5, use murmur3-128 for fast dedup, use SHA256 for cryptographic")
fun String.toMd5HashWithPrefix(): String = "md5_" + this.toMd5Hash()
