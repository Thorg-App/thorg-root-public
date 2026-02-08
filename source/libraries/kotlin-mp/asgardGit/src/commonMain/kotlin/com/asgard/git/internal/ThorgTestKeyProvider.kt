package com.asgard.git.internal

import com.asgard.ssh.IHavePrivateKeyContent
import com.asgard.ssh.PrivateKeyContent

class ThorgTestKeyProvider : IHavePrivateKeyContent {
  /** This is the key from
   * note name:[[tm.credentials.thorg-dev-test-access--DeveloperTestGithubAccount]]
   * note id:ohh89i6m4m8b9mvlfnv4v5b
   *
   * As discussed in the note this key should not have access to anything that we
   * are worried about, and shall only have access to the test repos.
   * */
  override val privateKeyContent: PrivateKeyContent
    get() =
      PrivateKeyContent(
        "-----BEGIN RSA PRIVATE KEY-----\n" +
          "MIIG5AIBAAKCAYEAn8kc+jp4aQaDXpBuehZXAKpvDIFxsk6xxJn++A6fNhdPU1P8\n" +
          "5VZUKeO7wENG21BedAMUw2wZILz3qsZ+yAC3vUWzQnMQeigyWX8tyRq3qy8V3ggi\n" +
          "ZR6Z+TKQY4vAbSG+dy4YSTJd1oSWfbtIgKmPpfQi9n3OnfQGB3rhDqGlJFq/ZXQE\n" +
          "CZzBSkgb+dLhlki+6Y57fFYn3U5bwUQn0QI0wj+kY/B2tIlI0k8/IO7umjtPeHAy\n" +
          "CcZFuVzGS0CchST9jhZNW4eQI0lCCvVeXreG2/leKTvrYSMlfRwk45N2VSakM3ZA\n" +
          "sDtvcFUjJ0YiZNPJp/v+vJf0V3rq9vpvichzvsYb0hjVq+egQ25WHIFtwAlsRYPc\n" +
          "d2PoAiuMcKEU99lOr5TJ/cgDxWdLQ2f61si+eC2xmtpKUBCHfi1u45K0+/EPz/9u\n" +
          "B66APz4upJ9lxagNsbzxASzB1PGvS1bnFg+dahYQNUfgpx1zShfxn6CvmpI7422n\n" +
          "669RlCpN8I4S56eLAgMBAAECggGAZCR1htZydNBiMTgwJVAvAvnOU3YlPe1YOLGT\n" +
          "PQBdBFejncP7sfhjE0Xpe9wuYnGCYQ81Si1LqlsElgGFn+/jODqg2Lqozwa2V6T/\n" +
          "mxSlnCIMgHV0qQ9+zNHF8L27wint51/6VJW+fh3m+7IPBKRApW/XIclDX3d69+Ep\n" +
          "gDQK/jfp0Lnfde7KrbV34yEpxTiefl6QQiL1JRxhIUWH9tR9IGkmrIQewZNxEm4c\n" +
          "UJWu8PbPHdqjYcDkHgJpPOynrEK7sWTLc1DOUw9R/0PJqFqcMKTgMvVj1rgqtOlL\n" +
          "wKCHgitLHILLx10+4HCPu71Zsm3kkivDVwZXnUyH4xWoEJjApQJWC1lBIQZxfzqa\n" +
          "vpN3mSHJGOBhCpZ7xh0nmXF/lQirUrtAftfFViPJEHIUz1P3KAYemLmuf2ijYWfk\n" +
          "4m01EP4+o8pPemmOQRT7xfIQpHIy82wpUXmZTePNsGGE/hFsEJqJwDbr9hV727zJ\n" +
          "xyBbQHum+Aw04lQ2qBAd0QZMfTUxAoHBAM8lBNk7euG5LSRteYYdBwxo25l7J7WU\n" +
          "UCiU3wAxe0BifvIsHXU4+v9QVBbKZlZV+upLFOrwHBMiRyp1tds0qY5THrBrVGOd\n" +
          "XrJFB6ojUeSGlr2Po9s5ajxC5WbhF6G7GW05aqbl8Uxv4Hs134fhYqrCD0PyOEj2\n" +
          "kvvHCSPUQL/bx4dzG1x+2PvODbFfn09xCe5Um6lshYt61sF1lvYyusEi1jZ2ShST\n" +
          "wPz3revUaue5mXxfAew9tBiOJ4PmL638lQKBwQDFeKa1Z0J39rCAVEHC+XtD/wwO\n" +
          "DdUVYDqnaQP8D/IdPNOe94pq1SRXZMQErAQoRbHruS5PmDjGjtTjwbLMrQlqLq9Q\n" +
          "BzPPCu3aIfO6twXT2UeScMmWhaw6QRIZT/HtZTh90BcD3MxX4GYOZKh7Q0/pHEN/\n" +
          "h3tKW2sBGhVCLivY8DmsgGK+k2JWugFYSAxtJbqk6RU5N7ka8wPxD3alE7T8pqAB\n" +
          "uzyd0otKKvASuGvVnmmQCSucMC26yrJAzVlP658CgcEAlMTlgo6xZkP0I+FsEeHv\n" +
          "Gf6FGOnWTxbBqyOgNSdUeZ1DxvHgBjxyJ8OtYODkNsVxe6uIzmK8BxHrQpdfkJt1\n" +
          "2v3fYJz08sYnKKljI9JSEmqHAIWVDPFjVvxEfWrT6hfR3xwJeOxULK1874B1lcVN\n" +
          "c44EIKxpuB0+2wzLh6v9BM33s1P8JqYDeHU4aFdgt1Fb7ItfcIK8Nrx2WGL3lMJC\n" +
          "VkuKxXqXIcgsJoJLqr/YN6yYizZAz0ZRfgE6aAR94dsxAoHAN6MrzVafqq8twap7\n" +
          "sNSb/2d/3QHWtKQdQofbIIzZmZVGxrZWII2XJKx2ch6JOVORsqnFO5XXAVLC9rzf\n" +
          "hL2INouax4CP/1jD9T61rjjdAnhoqwDuO2PER9GHqOwWbN2lEgWsRmFSjbvi5VFF\n" +
          "Cx3HCRX2ipsAiM3DE1dm//OEVSYyCcFOkQVzop3bvSTno2UK9mXZnfpuRAKObL//\n" +
          "nLk1uC22TWaUyJ7GsgnxBEVD1LdCZNvAlswYRlXP7WQuMs9fAoHBAJy6SajH33+4\n" +
          "vRW+C3BacNjYb0eWF9zJ+0I+htW8e9pmhATDe3HpBTZ1Y2rAB6GpPWT0qJ6UzqoT\n" +
          "PYgqbNgN5v4UItRHhbEQ67J+Dw82WywpJnAFWFqUYEjmncdGWhsJLFMeMwMfuA/4\n" +
          "ky+Ldj8UVke4eNpdWZewgHRZbSQ4twm5BqbtWnhHmCT29NHCElRcrLCkgcBNUQQ0\n" +
          "8uIZspr5JXgDy3rhSHMV3lW+/oMCUQsy8NN44X6sHIeOvLieKXge4A==\n" +
          "-----END RSA PRIVATE KEY-----\n",
      )
}
