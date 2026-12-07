package io.mcpgateway.adapter.out.external.crypto;

import io.mcpgateway.application.port.out.CredentialCipher;
import io.mcpgateway.domain.exception.DomainException;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** AES-256-GCM with a random 96-bit IV per encryption. Ciphertext = IV || tag+ciphertext. */
public final class AesGcmCredentialCipher implements CredentialCipher {

  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;

  private final SecretKeySpec key;
  private final SecureRandom random = new SecureRandom();

  public AesGcmCredentialCipher(byte[] key) {
    if (key == null || (key.length != 16 && key.length != 24 && key.length != 32)) {
      throw new IllegalArgumentException("AES key must be 16, 24, or 32 bytes");
    }
    this.key = new SecretKeySpec(key.clone(), "AES");
  }

  public static AesGcmCredentialCipher fromBase64(String base64Key) {
    if (base64Key == null || base64Key.isBlank()) {
      throw new IllegalArgumentException("Credential key is required");
    }
    return new AesGcmCredentialCipher(Base64.getDecoder().decode(base64Key));
  }

  public static String randomKeyBase64() {
    byte[] key = new byte[32];
    new SecureRandom().nextBytes(key);
    return Base64.getEncoder().encodeToString(key);
  }

  @Override
  public byte[] encrypt(byte[] plaintext) {
    if (plaintext == null) {
      throw new IllegalArgumentException("Plaintext is required");
    }
    try {
      byte[] iv = new byte[IV_BYTES];
      random.nextBytes(iv);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
      byte[] encrypted = cipher.doFinal(plaintext);
      return ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("Cannot encrypt credential", e);
    }
  }

  @Override
  public byte[] decrypt(byte[] ciphertext) {
    if (ciphertext == null || ciphertext.length <= IV_BYTES) {
      throw new CredentialDecryptionException("Ciphertext is too short");
    }
    try {
      byte[] iv = new byte[IV_BYTES];
      byte[] encrypted = new byte[ciphertext.length - IV_BYTES];
      System.arraycopy(ciphertext, 0, iv, 0, IV_BYTES);
      System.arraycopy(ciphertext, IV_BYTES, encrypted, 0, encrypted.length);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
      return cipher.doFinal(encrypted);
    } catch (AEADBadTagException e) {
      throw new CredentialDecryptionException("Credential failed authentication");
    } catch (GeneralSecurityException e) {
      throw new CredentialDecryptionException("Cannot decrypt credential");
    }
  }

  /** A failed decryption is a domain failure, never a library exception. */
  public static final class CredentialDecryptionException extends DomainException {

    public CredentialDecryptionException(String message) {
      super("credential_decryption_failed", message);
    }
  }
}
