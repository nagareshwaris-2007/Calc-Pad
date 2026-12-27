// Op.java: the four operations, each with the sign its key shows. (Done.)
//
// The signs are written as Unicode escapes, such as \u00D7 for the times sign: javac reads each escape as that
// one character, and the file itself stays plain ASCII, so it builds the same on every computer.

public enum Op {
    PLUS("+"), MINUS("\u2212"), TIMES("\u00D7"), DIVIDE("\u00F7");

    private final String sign;

    Op(String sign) {
        this.sign = sign;
    }

    // The sign on the operation's key.
    public String sign() {
        return sign;
    }

    // The operation whose key shows this sign, or null when no operation's key does.
    public static Op of(String sign) {
        for (Op op : values()) {
            if (op.sign.equals(sign)) {
                return op;
            }
        }
        return null;
    }
}
