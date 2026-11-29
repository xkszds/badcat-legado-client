package app.badcat.client.runtime

import android.webkit.JavascriptInterface
import app.badcat.engine.LegadoJsReplacementContext
import app.badcat.engine.LegadoReplacementBookContext
import app.badcat.engine.LegadoReplacementChapterContext
import cn.hutool.crypto.symmetric.SymmetricCrypto
import io.legado.app.help.JsEncodeUtils
import io.legado.app.help.crypto.AsymmetricCrypto
import io.legado.app.help.crypto.Sign
import io.legado.app.utils.MD5Utils
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35], manifest = Config.NONE)
class LegadoRegexJsExtensionsCompatibilityTest {
    private fun context(result: String = "match") = LegadoJsReplacementContext(
        ruleId = 26,
        ruleName = "replacement crypto fixture",
        result = result,
        timeoutMillisecond = 3_000,
        configuredTimeoutMillisecond = 3_000,
        book = LegadoReplacementBookContext(
            bookUrl = "https://source.example/book/1",
            origin = "https://source.example/",
            originName = "Fixture Source",
            name = "Fixture Book",
        ),
        chapter = LegadoReplacementChapterContext(
            url = "https://source.example/chapter/1",
            title = "Chapter 1",
            bookUrl = "https://source.example/book/1",
            index = 0,
            baseUrl = "https://source.example/",
        ),
    )

    private fun encrypt(transformation: String, key: ByteArray, iv: ByteArray?, plain: String): String {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, transformation.substringBefore('/')),
            if (iv == null) null else IvParameterSpec(iv),
        )
        return Base64.getEncoder().encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun replacementHelperImplementsAllPinnedInheritedMethodsAndOwnAbi() {
        val helper = LegadoRegexJsExtensions("ABI fixture")
        val interfaceMethods = JsEncodeUtils::class.java.declaredMethods
            .filterNot { it.isSynthetic || it.isBridge }
            .distinctBy { method ->
                method.name + ":" + method.parameterTypes.joinToString(",") { it.name }
            }
        val exposedMethods = helper.javaClass.methods.map { method ->
            method.name + ":" + method.parameterTypes.joinToString(",") { it.name }
        }.toSet()
        val exposedNames = helper.javaClass.methods.map { it.name }.toSet()

        assertEquals(30, interfaceMethods.size)
        interfaceMethods.forEach { method ->
            val signature = method.name + ":" + method.parameterTypes.joinToString(",") { it.name }
            assertTrue("Missing replacement method $signature", signature in exposedMethods)
        }
        assertEquals(4, interfaceMethods.count { it.name == "createSymmetricCrypto" })
        assertEquals(20, interfaceMethods.count {
            it.isAnnotationPresent(JavascriptInterface::class.java)
        })
        // The 18 Kotlin @Deprecated source annotations are verified by the exact pinned source-copy hash.
        // Kotlin @Deprecated is not a runtime java.lang.Deprecated reflection contract.
        assertTrue(helper is JsEncodeUtils)
        listOf("log", "logType", "t2s", "s2t", "get", "put").forEach {
            assertTrue("Missing RegexJsExtensions method $it", it in exposedNames)
        }
    }

    @Test
    fun md5DigestHmacChineseAndSymmetricReturnedObjectWorkThroughReplacementRhino() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("replacement helpers")
        val script = """
            var crypto = java.createSymmetricCrypto('AES/ECB/PKCS5Padding', '0123456789abcdef');
            var encrypted = crypto.encryptBase64('replacement crypto');
            [
              java.md5Encode('abc'),
              java.md5Encode16('abc'),
              java.digestHex('abc', 'SHA-256'),
              java.digestBase64Str('abc', 'SHA-256'),
              java.HMacHex('The quick brown fox jumps over the lazy dog', 'HmacSHA256', 'key'),
              java.HMacBase64('The quick brown fox jumps over the lazy dog', 'HmacSHA256', 'key'),
              java.t2s('繁體中文'),
              java.s2t('简体中文'),
              crypto.decryptStr(encrypted)
            ].join('|');
        """.trimIndent()
        val actual = session.evaluate(script, context())
        val sha256 = MessageDigest.getInstance("SHA-256").digest("abc".toByteArray())
        val hmac = Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec("key".toByteArray(), "HmacSHA256"))
            doFinal("The quick brown fox jumps over the lazy dog".toByteArray())
        }
        assertEquals(
            listOf(
                "900150983cd24fb0d6963f7d28e17f72",
                "3cd24fb0d6963f7d",
                sha256.joinToString("") { "%02x".format(it.toInt() and 0xff) },
                Base64.getEncoder().encodeToString(sha256),
                hmac.joinToString("") { "%02x".format(it.toInt() and 0xff) },
                Base64.getEncoder().encodeToString(hmac),
                "繁体中文",
                "簡體中文",
                "replacement crypto",
            ).joinToString("|"),
            actual,
        )
        assertEquals("900150983cd24fb0d6963f7d28e17f72", MD5Utils.md5Encode("abc"))
    }

    @Test
    fun allFourSymmetricFactoryOverloadsAndNullableRandomKeyAreUsable() {
        val helper = LegadoRegexJsExtensions("factory overloads")
        val key = "0123456789abcdef".toByteArray()
        val plain = "factory overload fixture"
        val iv = "abcdef0123456789".toByteArray()
        val cryptos: List<SymmetricCrypto> = listOf(
            helper.createSymmetricCrypto("AES/CBC/PKCS5Padding", key, iv),
            helper.createSymmetricCrypto("AES/ECB/PKCS5Padding", key),
            helper.createSymmetricCrypto("AES/ECB/PKCS5Padding", "0123456789abcdef"),
            helper.createSymmetricCrypto("AES/ECB/PKCS5Padding", "0123456789abcdef", null),
        )
        cryptos.forEachIndexed { index, crypto ->
            val cipher = crypto.encryptBase64("$plain-$index")
            assertEquals("$plain-$index", crypto.decryptStr(cipher))
        }
        val random = helper.createSymmetricCrypto(
            "AES/ECB/PKCS5Padding",
            null as ByteArray?,
            null as ByteArray?,
        )
        val randomCipher = random.encryptBase64("random-key fixture")
        assertEquals("random-key fixture", random.decryptStr(randomCipher))
    }

    @Test
    fun pinnedAesLegacyWrappersPreserveHistoricalQuirks() {
        val helper = LegadoRegexJsExtensions("AES legacy")
        val key = "0123456789abcdef"
        val iv = "abcdef0123456789"
        val plain = "Pinned AES compatibility fixture"
        val encrypted = encrypt("AES/CBC/PKCS5Padding", key.toByteArray(), iv.toByteArray(), plain)
        val keyBase64 = Base64.getEncoder().encodeToString(key.toByteArray())
        val ivBase64 = Base64.getEncoder().encodeToString(iv.toByteArray())

        assertArrayEquals(plain.toByteArray(), helper.aesDecodeToByteArray(
            encrypted, key, "AES/CBC/PKCS5Padding", iv,
        )!!)
        assertEquals(plain, helper.aesDecodeToString(encrypted, key, "AES/CBC/PKCS5Padding", iv))
        assertArrayEquals(plain.toByteArray(), helper.aesBase64DecodeToByteArray(
            encrypted, key, "AES/CBC/PKCS5Padding", iv,
        )!!)
        assertEquals(plain, helper.aesBase64DecodeToString(encrypted, key, "AES/CBC/PKCS5Padding", iv))
        assertEquals(plain, helper.aesDecodeArgsBase64Str(
            encrypted, keyBase64, "CBC", "PKCS5Padding", ivBase64,
        ))
        assertArrayEquals(plain.toByteArray(), helper.createSymmetricCrypto(
            "AES/CBC/PKCS5Padding", key, iv,
        ).decrypt(helper.aesEncodeToByteArray(
            plain, key, "AES/CBC/PKCS5Padding", iv,
        )!!))
        assertEquals(plain, helper.createSymmetricCrypto("AES/CBC/PKCS5Padding", key, iv)
            .decryptStr(helper.aesEncodeToBase64String(plain, key, "AES/CBC/PKCS5Padding", iv)!!))
        assertTrue(helper.aesEncodeToBase64ByteArray(
            plain, key, "AES/CBC/PKCS5Padding", iv,
        )!!.isNotEmpty())
        assertEquals(plain, helper.aesEncodeArgsBase64Str(
            plain, key, "CBC", "PKCS5Padding", iv,
        )?.let { helper.createSymmetricCrypto("AES/CBC/PKCS5Padding", key, iv).decryptStr(it) })
        // Pinned upstream quirk: this method decrypts its input instead of encrypting it.
        assertEquals(plain, helper.aesEncodeToString(encrypted, key, "AES/CBC/PKCS5Padding", iv))
    }

    @Test
    fun pinnedDesAndTripleDesLegacyWrappersPreserveTheirDifferentKeyIvEncoding() {
        val helper = LegadoRegexJsExtensions("DES legacy")
        val desKey = "12345678"
        val desIv = "abcdefgh"
        val desPlain = "Pinned DES compatibility"
        val desEncrypted = encrypt("DES/CBC/PKCS5Padding", desKey.toByteArray(), desIv.toByteArray(), desPlain)
        assertEquals(desPlain, helper.desDecodeToString(
            desEncrypted, desKey, "DES/CBC/PKCS5Padding", desIv,
        ))
        assertEquals(desPlain, helper.desBase64DecodeToString(
            desEncrypted, desKey, "DES/CBC/PKCS5Padding", desIv,
        ))
        val desEncoded = helper.desEncodeToBase64String(
            desPlain, desKey, "DES/CBC/PKCS5Padding", desIv,
        )
        assertEquals(desPlain, helper.createSymmetricCrypto(
            "DES/CBC/PKCS5Padding", desKey, desIv,
        ).decryptStr(desEncoded!!))
        assertTrue(helper.desEncodeToString(
            desPlain, desKey, "DES/CBC/PKCS5Padding", desIv,
        )!!.isNotEmpty())

        val tripleKey = "123456789012345678901234"
        val tripleIv = "abcdefgh"
        val triplePlain = "Pinned triple DES compatibility"
        val tripleEncrypted = encrypt(
            "DESede/CBC/PKCS5Padding",
            tripleKey.toByteArray(),
            tripleIv.toByteArray(),
            triplePlain,
        )
        val tripleKeyBase64 = Base64.getEncoder().encodeToString(tripleKey.toByteArray())
        assertEquals(triplePlain, helper.tripleDESDecodeStr(
            tripleEncrypted, tripleKey, "CBC", "PKCS5Padding", tripleIv,
        ))
        assertEquals(triplePlain, helper.tripleDESDecodeArgsBase64Str(
            tripleEncrypted, tripleKeyBase64, "CBC", "PKCS5Padding", tripleIv,
        ))
        val tripleEncoded = helper.tripleDESEncodeBase64Str(
            triplePlain, tripleKey, "CBC", "PKCS5Padding", tripleIv,
        )
        assertEquals(triplePlain, helper.createSymmetricCrypto(
            "DESede/CBC/PKCS5Padding", tripleKey, tripleIv,
        ).decryptStr(tripleEncoded!!))
        val tripleArgsEncoded = helper.tripleDESEncodeArgsBase64Str(
            triplePlain, tripleKeyBase64, "CBC", "PKCS5Padding", tripleIv,
        )
        assertEquals(triplePlain, helper.createSymmetricCrypto(
            "DESede/CBC/PKCS5Padding",
            Base64.getDecoder().decode(tripleKeyBase64),
            tripleIv.toByteArray(),
        ).decryptStr(tripleArgsEncoded!!))
    }

    @Test
    fun allCryptoFamiliesAndFactoryOverloadsDispatchThroughReplacementRhino() {
        val aesKey = "0123456789abcdef"
        val aesIv = "abcdef0123456789"
        val aesPlain = "Pinned AES Rhino dispatch"
        val aesEncrypted = encrypt("AES/CBC/PKCS5Padding", aesKey.toByteArray(), aesIv.toByteArray(), aesPlain)
        val aesKeyBase64 = Base64.getEncoder().encodeToString(aesKey.toByteArray())
        val aesIvBase64 = Base64.getEncoder().encodeToString(aesIv.toByteArray())

        val desKey = "12345678"
        val desIv = "abcdefgh"
        val desPlain = "Pinned DES Rhino dispatch"
        val desEncrypted = encrypt("DES/CBC/PKCS5Padding", desKey.toByteArray(), desIv.toByteArray(), desPlain)

        val tripleKey = "123456789012345678901234"
        val tripleIv = "abcdefgh"
        val triplePlain = "Pinned 3DES Rhino dispatch"
        val tripleEncrypted = encrypt(
            "DESede/CBC/PKCS5Padding",
            tripleKey.toByteArray(),
            tripleIv.toByteArray(),
            triplePlain,
        )
        val tripleKeyBase64 = Base64.getEncoder().encodeToString(tripleKey.toByteArray())

        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val publicKeyBase64 = Base64.getEncoder().encodeToString(pair.public.encoded)
        val privateKeyBase64 = Base64.getEncoder().encodeToString(pair.private.encoded)

        val script = """
            var Base64 = Packages.java.util.Base64;
            var aesByteArrayIv = java.createSymmetricCrypto(
              'AES/CBC/PKCS5Padding',
              Base64.getDecoder().decode('$aesKeyBase64'),
              Base64.getDecoder().decode('$aesIvBase64')
            );
            var aesByteArray = java.createSymmetricCrypto(
              'AES/ECB/PKCS5Padding',
              Base64.getDecoder().decode('$aesKeyBase64')
            );
            var aesString = java.createSymmetricCrypto('AES/ECB/PKCS5Padding', '$aesKey');
            var aesStringIv = java.createSymmetricCrypto(
              'AES/CBC/PKCS5Padding', '$aesKey', '$aesIv'
            );
            var methods = Packages.app.badcat.client.runtime.LegadoRegexJsExtensions.class.getMethods();
            var nullableByteArrayFactory = null;
            for (var i = 0; i < methods.length; i++) {
              var candidate = methods[i];
              if (candidate.getName() !== 'createSymmetricCrypto') continue;
              var parameterTypes = candidate.getParameterTypes();
              if (parameterTypes.length === 3
                  && parameterTypes[0].getName() === 'java.lang.String'
                  && parameterTypes[1].getName() === '[B'
                  && parameterTypes[2].getName() === '[B') {
                nullableByteArrayFactory = candidate;
                break;
              }
            }
            if (nullableByteArrayFactory === null) {
              throw new Error('Nullable ByteArray factory overload not found');
            }
            var invokeArgs = Packages.java.lang.reflect.Array.newInstance(
              Packages.java.lang.Object.class, 3
            );
            invokeArgs[0] = 'AES/ECB/PKCS5Padding';
            invokeArgs[1] = null;
            invokeArgs[2] = null;
            var aesRandom = nullableByteArrayFactory.invoke(java, invokeArgs);

            var aesByteArrayIvRoundTrip = aesByteArrayIv.decryptStr(
              aesByteArrayIv.encryptBase64('factory-byte-array-iv')
            );
            var aesByteArrayRoundTrip = aesByteArray.decryptStr(
              aesByteArray.encryptBase64('factory-byte-array')
            );
            var aesStringRoundTrip = aesString.decryptStr(
              aesString.encryptBase64('factory-string')
            );
            var aesStringIvRoundTrip = aesStringIv.decryptStr(
              aesStringIv.encryptBase64('factory-string-iv')
            );
            var aesRandomRoundTrip = aesRandom.decryptStr(
              aesRandom.encryptBase64('factory-random-null-key')
            );

            var aesDecodeBytes = java.aesDecodeToByteArray(
              '$aesEncrypted', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesBase64DecodeBytes = java.aesBase64DecodeToByteArray(
              '$aesEncrypted', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesDecodeString = java.aesDecodeToString(
              '$aesEncrypted', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesBase64DecodeString = java.aesBase64DecodeToString(
              '$aesEncrypted', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesDecodeArgs = java.aesDecodeArgsBase64Str(
              '$aesEncrypted', '$aesKeyBase64', 'CBC', 'PKCS5Padding', '$aesIvBase64'
            );
            var aesEncodeBytes = java.aesEncodeToByteArray(
              '$aesPlain', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesEncodeBase64Bytes = java.aesEncodeToBase64ByteArray(
              '$aesPlain', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesEncodeBase64 = java.aesEncodeToBase64String(
              '$aesPlain', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );
            var aesEncodeBase64RoundTrip = aesByteArrayIv.decryptStr(aesEncodeBase64);
            var aesEncodeArgs = java.aesEncodeArgsBase64Str(
              '$aesPlain', '$aesKeyBase64', 'CBC', 'PKCS5Padding', '$aesIv'
            );
            var aesArgsCrypto = java.createSymmetricCrypto(
              'AES/CBC/PKCS5Padding', '$aesKeyBase64', '$aesIv'
            );
            var aesEncodeArgsRoundTrip = aesArgsCrypto.decryptStr(aesEncodeArgs);
            var aesLegacyEncodeString = java.aesEncodeToString(
              '$aesEncrypted', '$aesKey', 'AES/CBC/PKCS5Padding', '$aesIv'
            );

            var desDecode = java.desDecodeToString(
              '$desEncrypted', '$desKey', 'DES/CBC/PKCS5Padding', '$desIv'
            );
            var desBase64Decode = java.desBase64DecodeToString(
              '$desEncrypted', '$desKey', 'DES/CBC/PKCS5Padding', '$desIv'
            );
            var desEncodeRaw = java.desEncodeToString(
              '$desPlain', '$desKey', 'DES/CBC/PKCS5Padding', '$desIv'
            );
            var desEncodeBase64 = java.desEncodeToBase64String(
              '$desPlain', '$desKey', 'DES/CBC/PKCS5Padding', '$desIv'
            );
            var desCrypto = java.createSymmetricCrypto(
              'DES/CBC/PKCS5Padding', '$desKey', '$desIv'
            );
            var desEncodeRoundTrip = desCrypto.decryptStr(desEncodeBase64);

            var tripleDecode = java.tripleDESDecodeStr(
              '$tripleEncrypted', '$tripleKey', 'CBC', 'PKCS5Padding', '$tripleIv'
            );
            var tripleDecodeArgs = java.tripleDESDecodeArgsBase64Str(
              '$tripleEncrypted', '$tripleKeyBase64', 'CBC', 'PKCS5Padding', '$tripleIv'
            );
            var tripleEncodeBase64 = java.tripleDESEncodeBase64Str(
              '$triplePlain', '$tripleKey', 'CBC', 'PKCS5Padding', '$tripleIv'
            );
            var tripleCrypto = java.createSymmetricCrypto(
              'DESede/CBC/PKCS5Padding', '$tripleKey', '$tripleIv'
            );
            var tripleEncodeRoundTrip = tripleCrypto.decryptStr(tripleEncodeBase64);
            var tripleEncodeArgs = java.tripleDESEncodeArgsBase64Str(
              '$triplePlain', '$tripleKeyBase64', 'CBC', 'PKCS5Padding', '$tripleIv'
            );
            var tripleArgsCrypto = java.createSymmetricCrypto(
              'DESede/CBC/PKCS5Padding',
              Base64.getDecoder().decode('$tripleKeyBase64'),
              new Packages.java.lang.String('$tripleIv').getBytes()
            );
            var tripleEncodeArgsRoundTrip = tripleArgsCrypto.decryptStr(tripleEncodeArgs);

            var asymmetric = java.createAsymmetricCrypto('RSA');
            asymmetric.setPublicKey(Base64.getDecoder().decode('$publicKeyBase64'));
            asymmetric.setPrivateKey(Base64.getDecoder().decode('$privateKeyBase64'));
            var rsaCipherBase64 = asymmetric.encryptBase64('replacement-rsa-dispatch');
            var rsaPlainBase64 = asymmetric.decryptStr(rsaCipherBase64, false);
            var rsaCipherHex = asymmetric.encryptHex('replacement-rsa-hex-dispatch');
            var rsaPlainHex = asymmetric.decryptStr(rsaCipherHex, false);

            var signer = java.createSign('SHA256withRSA');
            signer.setPrivateKey(Base64.getDecoder().decode('$privateKeyBase64'));
            signer.setPublicKey(Base64.getDecoder().decode('$publicKeyBase64'));
            var signature = signer.sign('replacement-sign-dispatch');
            var signatureValid = signer.verify(
              new Packages.java.lang.String('replacement-sign-dispatch').getBytes(),
              signature
            );

            [
              aesByteArrayIvRoundTrip,
              aesByteArrayRoundTrip,
              aesStringRoundTrip,
              aesStringIvRoundTrip,
              aesRandomRoundTrip,
              aesDecodeBytes.length === '$aesPlain'.length,
              aesBase64DecodeBytes.length === '$aesPlain'.length,
              aesDecodeString,
              aesBase64DecodeString,
              aesDecodeArgs,
              aesEncodeBytes.length > 0,
              aesEncodeBase64Bytes.length > 0,
              aesEncodeBase64RoundTrip,
              aesEncodeArgsRoundTrip,
              aesLegacyEncodeString,
              desDecode,
              desBase64Decode,
              desEncodeRaw.length > 0,
              desEncodeRoundTrip,
              tripleDecode,
              tripleDecodeArgs,
              tripleEncodeRoundTrip,
              tripleEncodeArgsRoundTrip,
              rsaPlainBase64,
              rsaPlainHex,
              signatureValid
            ].join('|');
        """.trimIndent()

        val actual = RhinoLegadoJsReplacementEvaluator()
            .createSession("all crypto Rhino dispatch")
            .evaluate(script, context())

        assertEquals(
            listOf(
                "factory-byte-array-iv",
                "factory-byte-array",
                "factory-string",
                "factory-string-iv",
                "factory-random-null-key",
                "true",
                "true",
                aesPlain,
                aesPlain,
                aesPlain,
                "true",
                "true",
                aesPlain,
                aesPlain,
                aesPlain,
                desPlain,
                desPlain,
                "true",
                desPlain,
                triplePlain,
                triplePlain,
                triplePlain,
                triplePlain,
                "replacement-rsa-dispatch",
                "replacement-rsa-hex-dispatch",
                "true",
            ).joinToString("|"),
            actual,
        )
    }

    @Test
    fun nullNullFactoryOverloadRemainsAmbiguousThroughReplacementRhino() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("ambiguous null factory")

        val error = assertThrows(UnsupportedOperationException::class.java) {
            session.evaluate(
                "java.createSymmetricCrypto('AES/ECB/PKCS5Padding', null, null)",
                context(),
            )
        }
        assertTrue(error.message.orEmpty().contains("ambiguous"))
    }

    @Test
    fun malformedCryptoArgumentsSurfaceAsReplacementScriptErrors() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("invalid crypto arguments")

        assertThrows(UnsupportedOperationException::class.java) {
            session.evaluate(
                "java.createSymmetricCrypto('not-a-transformation', 'key').encryptBase64('x')",
                context(),
            )
        }
        assertThrows(UnsupportedOperationException::class.java) {
            session.evaluate(
                "java.aesDecodeArgsBase64Str('cipher', '***', 'CBC', 'PKCS5Padding', '***')",
                context(),
            )
        }
    }

    @Test
    fun asymmetricAndSignFactoriesExposeCryptoObjectsAndEnforceDocumentedHostBounds() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val asymmetric: AsymmetricCrypto = LegadoRegexJsExtensions("RSA").createAsymmetricCrypto("RSA")
            .apply {
                setPublicKey(pair.public.encoded)
                setPrivateKey(pair.private.encoded)
            }
        val encrypted = asymmetric.encryptBase64("Pinned RSA fixture")
        assertEquals("Pinned RSA fixture", asymmetric.decryptStr(encrypted, false))
        assertEquals("Pinned RSA fixture", asymmetric.decryptStr(
            asymmetric.encryptHex("Pinned RSA fixture"), false,
        ))

        val signer: Sign = LegadoRegexJsExtensions("sign").createSign("SHA256withRSA")
            .apply {
                setPrivateKey(pair.private.encoded)
                setPublicKey(pair.public.encoded)
            }
        val signed = signer.sign("Pinned signature fixture")
        assertTrue(signer.verify("Pinned signature fixture".toByteArray(), signed))

        val oversized = ByteArray(2 * 1024 * 1024 + 1)
        assertThrows(IllegalArgumentException::class.java) {
            LegadoRegexJsExtensions("bounded RSA").createAsymmetricCrypto("RSA").encrypt(oversized)
        }
        assertThrows(IllegalArgumentException::class.java) {
            LegadoRegexJsExtensions("bounded sign").createSign("SHA256withRSA").sign(oversized)
        }
    }
}
