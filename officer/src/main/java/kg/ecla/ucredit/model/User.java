package kg.ecla.ucredit.model;

/** @param passwordHash "salt:hash" made by PBKDF2
 *  @param keySalt      Base64 salt for deriving the encryption key */
public record User(long id, String username, String passwordHash, String keySalt) {
}
