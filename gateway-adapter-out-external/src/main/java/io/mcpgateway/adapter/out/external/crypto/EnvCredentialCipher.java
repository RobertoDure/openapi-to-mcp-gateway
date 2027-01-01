package io.mcpgateway.adapter.out.external.crypto;

import io.mcpgateway.application.port.out.CredentialCipher;
import io.mcpgateway.domain.exception.CredentialEncryptionUnavailableException;

/**
 * Lazily resolves the credential key so the gateway can still start for teams that have not
 * configured UI-managed credentials yet.
 */
public final class EnvCredentialCipher implements CredentialCipher {

  private final EnvKeyProvider keys;

  public EnvCredentialCipher(String keyBase64) {
    this.keys = new EnvKeyProvider(keyBase64);
  }

  @Override
  public byte[] encrypt(byte[] plaintext) {
    return delegate().encrypt(plaintext);
  }

  @Override
  public byte[] decrypt(byte[] ciphertext) {
    return delegate().decrypt(ciphertext);
  }

  private CredentialCipher delegate() {
    if (!keys.configured()) {
      throw new CredentialEncryptionUnavailableException();
    }
    return keys.cipher();
  }
}
