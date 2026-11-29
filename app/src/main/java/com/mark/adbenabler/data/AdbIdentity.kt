package com.mark.adbenabler.data

import android.content.Context
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.concurrent.TimeUnit

class AdbIdentity(context: Context) : AbsAdbConnectionManager() {

    private val key: PrivateKey
    private val cert: Certificate

    init {
        val pair = getOrCreateIdentity(context.applicationContext)
        key = pair.first
        cert = pair.second
        setApi(Build.VERSION.SDK_INT)
        setTimeout(8, TimeUnit.SECONDS)
        setThrowOnUnauthorised(true)
    }

    override fun getPrivateKey(): PrivateKey = key
    override fun getCertificate(): Certificate = cert
    override fun getDeviceName(): String = "ADB5555Enabler"

    companion object {
        @Volatile
        private var cachedIdentity: Pair<PrivateKey, Certificate>? = null
        private val lock = Any()

        private fun getOrCreateIdentity(context: Context): Pair<PrivateKey, Certificate> {
            cachedIdentity?.let { return it }
            synchronized(lock) {
                cachedIdentity?.let { return it }
                val directory = File(context.noBackupFilesDir, "adb-identity").apply { mkdirs() }
                val keyFile = File(directory, "private.der")
                val certFile = File(directory, "certificate.der")
                if (!keyFile.exists() || !certFile.exists()) {
                    val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
                    val subject = X500Name("CN=ADB 5555 Enabler")
                    val now = System.currentTimeMillis()
                    val provider = BouncyCastleProvider()
                    val builder = JcaX509v3CertificateBuilder(
                        subject,
                        BigInteger(128, SecureRandom()),
                        Date(now - 86_400_000L),
                        Date(now + 315_360_000_000L),
                        subject,
                        pair.public
                    )
                    val certificate = JcaX509CertificateConverter()
                        .setProvider(provider)
                        .getCertificate(
                            builder.build(
                                JcaContentSignerBuilder("SHA256withRSA")
                                    .setProvider(provider)
                                    .build(pair.private)
                            )
                        )
                    keyFile.writeBytes(pair.private.encoded)
                    certFile.writeBytes(certificate.encoded)
                }
                val loadedKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
                val loadedCert = certFile.inputStream().use {
                    CertificateFactory.getInstance("X.509").generateCertificate(it)
                }
                return Pair(loadedKey, loadedCert).also { cachedIdentity = it }
            }
        }
    }
}
