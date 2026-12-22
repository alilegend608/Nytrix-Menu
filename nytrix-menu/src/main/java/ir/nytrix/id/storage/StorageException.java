package ir.nytrix.id.storage;

/** Checked exception for any storage failure. */
public class StorageException extends Exception {

    private static final long serialVersionUID = 1L;

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
