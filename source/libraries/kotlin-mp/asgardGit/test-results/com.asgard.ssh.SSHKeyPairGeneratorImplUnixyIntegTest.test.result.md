---
spec: "com.asgard.ssh.SSHKeyPairGeneratorImplUnixyIntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- SSHKeyPairGeneratorImplUnixyIntegTest
  - generateGithubCompatibleKeyPair tests
    - WHEN key is generated
      - [PASS] THEN command line tool 'ssh-keygen' generated public key should match up with our java generated public key (from the same private key)
      - [PASS] THEN private key should not be empty
      - [PASS] THEN public key should not be empty
      - [PASS] THEN public key should not be equal to private key
      - [PASS] THEN public key should start with ssh-rsa
    - [PASS] WHEN two keys are generated THEN they should be different
