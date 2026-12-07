package io.mcpgateway.adapter.out.external.crypto;

/** Resolves the credential key from the environment. No key is ever committed. */
public final class EnvKeyProvider {

  public static final String VARIABLE = "GATEWAY_CREDENTIAL_KEY";

  private final String keyBase64;

  public EnvKeyProvider(String keyBase64) {
    this.keyBase64 = keyBase64;
  }

  public AesGcmCredentialCipher cipher() {
    if (keyBase64 == null || keyBase64.isBlank()) {
      throw new IllegalStateException(VARIABLE + " is not set");
    }
    return AesGcmCredentialCipher.fromBase64(keyBase64);
  }

  public boolean configured() {
    return keyBase64 != null && !keyBase64.isBlank();
  }
}
