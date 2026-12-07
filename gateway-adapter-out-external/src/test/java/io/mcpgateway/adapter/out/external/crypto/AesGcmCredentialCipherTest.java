package io.mcpgateway.adapter.out.external.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AesGcmCredentialCipherTest {

  private final AesGcmCredentialCipher cipher =
      AesGcmCredentialCipher.fromBase64(AesGcmCredentialCipher.randomKeyBase64());

  @Test
  void roundTripsAndUsesAFreshIv() {
    byte[] plaintext = "upstream-secret".getBytes(StandardCharsets.UTF_8);
    byte[] first = cipher.encrypt(plaintext);
    byte[] second = cipher.encrypt(plaintext);
    assertThat(first).isNotEqualTo(second);
    assertThat(cipher.decrypt(first)).isEqualTo(plaintext);
    assertThat(cipher.decrypt(second)).isEqualTo(plaintext);
  }

  @Test
  void refusesAWrongKey() {
    AesGcmCredentialCipher other =
        AesGcmCredentialCipher.fromBase64(AesGcmCredentialCipher.randomKeyBase64());
    byte[] ciphertext = cipher.encrypt("secret".getBytes(StandardCharsets.UTF_8));
    assertThatThrownBy(() -> other.decrypt(ciphertext))
        .isInstanceOf(AesGcmCredentialCipher.CredentialDecryptionException.class);
  }

  @Test
  void refusesTamperedCiphertext() {
    byte[] ciphertext = cipher.encrypt("secret".getBytes(StandardCharsets.UTF_8));
    ciphertext[ciphertext.length - 1] ^= 0x01;
    assertThatThrownBy(() -> cipher.decrypt(ciphertext))
        .isInstanceOf(AesGcmCredentialCipher.CredentialDecryptionException.class);
  }

  @Test
  void refusesAKeyOfTheWrongSize() {
    assertThatThrownBy(() -> new AesGcmCredentialCipher(new byte[7]))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
