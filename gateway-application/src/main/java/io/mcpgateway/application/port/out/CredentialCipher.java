package io.mcpgateway.application.port.out;

/** Encrypt and decrypt secrets. The core only ever sees opaque bytes. */
public interface CredentialCipher {

  byte[] encrypt(byte[] plaintext);

  byte[] decrypt(byte[] ciphertext);
}
