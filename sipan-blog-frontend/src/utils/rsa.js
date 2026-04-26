import JSEncrypt from 'jsencrypt'

/**
 * RSA 加密工具类
 * 用于前端密码加密传输
 */
class RsaUtil {
  // 公钥（由后端生成并提供）
  static publicKey = `-----BEGIN PUBLIC KEY-----
MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAsrwrzzlsMWG/1hQbOkSP
IoeiJs4yZCpXvSPYgJKaWXDwdCBYi5vnojfMqLeIwVjTjW+3fW8UMhjrJNvaTOLh
7JrkKp1SFgV0bAsozgUNSumztlInHIAI4VOaUStmRArupltlGdJTeLdQ3ieH4jWu
h3PUN20+BN/6lSDOfqeq4aNtISS7DEhKdRXIUOlImFOPukaiAKdJTuQXIiyx04oV
f8zkmgwFG/O/KBfk4c9aQPtwyBPI0pX8HOjnPXVKQVzbAPn+s0dT1y4R28jnjem0
apy0e55Zy5siJoh6is95krsYoDkxc7GdfHRUNbgQekghzexODw0X4umpOHGXq3CG
OQIDAQAB
-----END PUBLIC KEY-----`

  /**
   * 使用公钥加密数据
   * @param {string} data - 要加密的明文数据
   * @returns {string} - 加密后的 Base64 字符串
   */
  static encrypt(data) {
    try {
      const encryptor = new JSEncrypt()
      encryptor.setPublicKey(this.publicKey)
      const encrypted = encryptor.encrypt(data)
      if (!encrypted) {
        throw new Error('RSA 加密失败')
      }
      return encrypted
    } catch (error) {
      console.error('RSA 加密错误:', error)
      throw new Error('密码加密失败')
    }
  }

  /**
   * 设置公钥
   * @param {string} publicKey - PEM 格式的公钥
   */
  static setPublicKey(publicKey) {
    this.publicKey = publicKey
  }
}

export default RsaUtil
