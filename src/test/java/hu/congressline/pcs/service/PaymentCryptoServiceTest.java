package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.enumeration.Currency;
import hu.congressline.pcs.service.dto.kh.EchoRequest;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentCryptoServiceTest {

    private static final String RSA = "RSA";
    private static final String SHA_256 = "SHA256withRSA";
    private static final String MERCHANT_ID = "M123";

    private PaymentCryptoService paymentCryptoService;
    private KeyPair keyPair;

    @BeforeEach
    void setUp(@TempDir Path tempDir) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(RSA);
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        Files.write(tempDir.resolve("kh-private-key-" + MERCHANT_ID + ".der"), keyPair.getPrivate().getEncoded());

        ApplicationProperties properties = new ApplicationProperties();
        ApplicationProperties.Gateway gateway = new ApplicationProperties.Gateway();
        gateway.setPaymentKeyFilePath(tempDir.toString());
        gateway.setMerchantIdForHUF(MERCHANT_ID);
        gateway.setMerchantIdForEUR(MERCHANT_ID);
        properties.getPayment().setGateway(gateway);

        paymentCryptoService = new PaymentCryptoService(properties);
    }

    @Test
    void createSignature_fillsDttmAndProducesAVerifiableSignature() throws Exception {
        EchoRequest request = new EchoRequest(MERCHANT_ID);

        paymentCryptoService.createSignature(Currency.HUF, request);

        assertThat(request.getDttm()).isNotBlank();
        assertThat(request.getSignature()).isNotBlank();

        Signature verifier = Signature.getInstance(SHA_256);
        verifier.initVerify(keyPair.getPublic());
        verifier.update(request.toSign().getBytes(StandardCharsets.UTF_8));
        boolean valid = verifier.verify(Base64.getDecoder().decode(request.getSignature()));

        assertThat(valid).isTrue();
    }

    @Test
    void createSignature_reusesTheLoadedPrivateKeyAcrossCalls() throws Exception {
        EchoRequest first = new EchoRequest(MERCHANT_ID);
        paymentCryptoService.createSignature(Currency.HUF, first);

        EchoRequest second = new EchoRequest(MERCHANT_ID);
        paymentCryptoService.createSignature(Currency.HUF, second);

        Signature verifier = Signature.getInstance(SHA_256);
        verifier.initVerify(keyPair.getPublic());
        verifier.update(second.toSign().getBytes(StandardCharsets.UTF_8));
        boolean valid = verifier.verify(Base64.getDecoder().decode(second.getSignature()));

        assertThat(valid).isTrue();
    }
}
