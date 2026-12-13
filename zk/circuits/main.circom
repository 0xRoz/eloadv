pragma circom 2.1.9;

include "lib/circomlib/circuits/comparators.circom";
include "lib/circomlib/circuits/sha256/sha256.circom";

template BigEndianBits(width) {
    signal input value;
    signal output bits[width];

    component binary = Num2Bits(width);
    binary.in <== value;
    for (var index = 0; index < width; index++) {
        bits[index] <== binary.out[width - 1 - index];
    }
}

template BrazilianNumberBits() {
    signal input value;
    signal output bits[40];

    component binary = BigEndianBits(40);
    binary.value <== value;

    // The encoding is the fixed-width national number, with up to 11 decimal digits.
    component inRange = LessThan(40);
    inRange.in[0] <== value;
    inRange.in[1] <== 100000000000;
    inRange.out === 1;

    for (var index = 0; index < 40; index++) {
        bits[index] <== binary.bits[index];
    }
}

template DigestHalves() {
    signal input bits[256];
    signal output high;
    signal output low;

    var highValue = 0;
    var lowValue = 0;
    for (var index = 0; index < 128; index++) {
        highValue = highValue * 2 + bits[index];
        lowValue = lowValue * 2 + bits[128 + index];
    }
    high <== highValue;
    low <== lowValue;
}

template EloAdvCheck() {
    signal output authorized;
    signal output registryHigh;
    signal output registryLow;
    signal output queryHigh;
    signal output queryLow;

    signal input version;
    signal input requestNonce;
    signal input registrySalt;
    signal input querySalt;
    signal input active[4];
    signal input channels[4];
    signal input query;

    component versionBits = BigEndianBits(32);
    versionBits.value <== version;
    component nonceBits = BigEndianBits(64);
    nonceBits.value <== requestNonce;
    component registrySaltBits = BigEndianBits(128);
    registrySaltBits.value <== registrySalt;
    component querySaltBits = BigEndianBits(128);
    querySaltBits.value <== querySalt;
    component queryNumber = BrazilianNumberBits();
    queryNumber.value <== query;
    component queryIsZero = IsZero();
    queryIsZero.in <== query;
    queryIsZero.out === 0;

    // ELOR || version || registry salt || four slots (flag byte + 5-byte number).
    component registryHash = Sha256(384);
    // ELOQ || version || request nonce || query salt || 5-byte number.
    component queryHash = Sha256(296);
    for (var index = 0; index < 32; index++) {
        registryHash.in[index] <== (0x454c4f52 >> (31 - index)) & 1;
        queryHash.in[index] <== (0x454c4f51 >> (31 - index)) & 1;
        registryHash.in[32 + index] <== versionBits.bits[index];
        queryHash.in[32 + index] <== versionBits.bits[index];
    }
    for (var index = 0; index < 64; index++) {
        queryHash.in[64 + index] <== nonceBits.bits[index];
    }
    for (var index = 0; index < 128; index++) {
        registryHash.in[64 + index] <== registrySaltBits.bits[index];
        queryHash.in[128 + index] <== querySaltBits.bits[index];
    }
    for (var index = 0; index < 40; index++) {
        queryHash.in[256 + index] <== queryNumber.bits[index];
    }

    component slotNumber[4];
    component slotIsZero[4];
    component equalsQuery[4];
    signal slotMatch[4];
    signal noMatch[5];
    noMatch[0] <== 1;

    for (var slot = 0; slot < 4; slot++) {
        active[slot] * (active[slot] - 1) === 0;
        channels[slot] * (1 - active[slot]) === 0;

        slotIsZero[slot] = IsZero();
        slotIsZero[slot].in <== channels[slot];
        active[slot] * slotIsZero[slot].out === 0;

        slotNumber[slot] = BrazilianNumberBits();
        slotNumber[slot].value <== channels[slot];
        for (var bit = 0; bit < 7; bit++) {
            registryHash.in[192 + 48 * slot + bit] <== 0;
        }
        registryHash.in[199 + 48 * slot] <== active[slot];
        for (var bit = 0; bit < 40; bit++) {
            registryHash.in[200 + 48 * slot + bit] <== slotNumber[slot].bits[bit];
        }

        equalsQuery[slot] = IsEqual();
        equalsQuery[slot].in[0] <== channels[slot];
        equalsQuery[slot].in[1] <== query;
        slotMatch[slot] <== active[slot] * equalsQuery[slot].out;
        noMatch[slot + 1] <== noMatch[slot] * (1 - slotMatch[slot]);
    }
    authorized <== 1 - noMatch[4];

    component registryDigest = DigestHalves();
    component queryDigest = DigestHalves();
    for (var index = 0; index < 256; index++) {
        registryDigest.bits[index] <== registryHash.out[index];
        queryDigest.bits[index] <== queryHash.out[index];
    }
    registryHigh <== registryDigest.high;
    registryLow <== registryDigest.low;
    queryHigh <== queryDigest.high;
    queryLow <== queryDigest.low;
}

component main {public [version, requestNonce]} = EloAdvCheck();
