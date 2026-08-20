package com.koleq.hellocard;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;
import javacard.framework.JCSystem;

public class HelloApplet extends Applet {
    // java card doesn't have 

    // INS for HELLO
    private static final byte INS_SAY_HELLO = (byte) 0x10;

    // HELLO response
    private static final byte[] HELLO_BYTES = {
            'H', 'e', 'l', 'l', 'o', ' ', 'W', 'o', 'r', 'l', 'd', '!'
    };

    // INS for CMD
    private static final byte INS_CMD = (byte) 0x11;

    private static final byte[] PING = {
        'p', 'i', 'n', 'g'
    };

    private static final byte[] PONG = {
        'p', 'o', 'n', 'g'
    };

    private static final byte[] FREE = {
        'f', 'r', 'e', 'e'
    };

    private static final byte INS_COUNTER = (byte) 0x12;

    private static final byte P1_INCREMENT = (byte) 0x01;
    private static final byte P1_DECREMENT = (byte) 0x02;
    private static final byte P1_SHOW = (byte) 0x03;
    private static final byte P1_RESET = (byte) 0x04;

    private short counter;

    private static final byte INS_ECHO = (byte) 0x13;

    // Required install function.
    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new HelloApplet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        byte ins = buf[ISO7816.OFFSET_INS];

        short length = 0;

        // =====================================================================
        // YOUR CODE GOES HERE INSIDE THIS SWITCH STATEMENT!
        // =====================================================================
        switch (ins) {
            case (byte) 0x00:
                // Do nothing, just return success (90 00)
                break;

            case INS_SAY_HELLO:
                short le = apdu.setOutgoing();

                if (le != (short) HELLO_BYTES.length) {
                    apdu.setOutgoingLength((short) HELLO_BYTES.length);
                }

                apdu.sendBytesLong(
                    HELLO_BYTES,
                    (short) 0,
                    (short) HELLO_BYTES.length
                );
                break;

            case INS_CMD:
                length = apdu.setIncomingAndReceive();

                // Check if payload matches PING
                if (length == (short) PING.length && Util.arrayCompare(
                        buf,
                        ISO7816.OFFSET_CDATA,
                        PING,
                        (short) 0,
                        (short) PING.length
                    ) == 0) {

                    apdu.setOutgoing();
                    apdu.setOutgoingLength((short) PONG.length);
                    apdu.sendBytesLong(
                        PONG,
                        (short) 0,
                        (short) PONG.length
                    );
                    break;
                }

                // Check if payload matches FREE
                if (length == (short) FREE.length && Util.arrayCompare(
                        buf,
                        ISO7816.OFFSET_CDATA,
                        FREE,
                        (short) 0,
                        (short) FREE.length
                    ) == 0) {

                    // Query persistent EEPROM and transient RAM
                    short freePersistent = JCSystem.getAvailableMemory(JCSystem.MEMORY_TYPE_PERSISTENT);
                    short freeRAM = JCSystem.getAvailableMemory(JCSystem.MEMORY_TYPE_TRANSIENT_RESET);

                    // Load big-endian shorts into APDU buffer
                    buf[0] = (byte) (freePersistent >> 8);
                    buf[1] = (byte) (freePersistent & 0xFF);
                    buf[2] = (byte) (freeRAM >> 8);
                    buf[3] = (byte) (freeRAM & 0xFF);

                    //Send response
                    apdu.setOutgoingAndSend((short) 0, (short) 4);
                    break;
                }

                // If no command matches, throw invalid data exception
                ISOException.throwIt(ISO7816.SW_DATA_INVALID);
                break;

            case INS_COUNTER:
                apdu.setIncomingAndReceive();

                byte p1 = buf[ISO7816.OFFSET_P1];
                byte p2 = buf[ISO7816.OFFSET_P2];

                switch (p1) {
                    case P1_INCREMENT:
                        if (p2 == (byte) 0x00) {
                            counter++;
                        } else {
                            counter += p2;
                        }
                        break;

                    case P1_DECREMENT:
                        if (p2 == (byte) 0x00) {
                            counter--;
                        } else {
                            counter -= p2;
                        }
                        break;

                    case P1_SHOW:
                        break;

                    case P1_RESET:
                        counter = 0;
                        break;

                    default:
                        ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
                }

                Util.setShort(buf, (short) 0, counter);
                apdu.setOutgoingAndSend((short) 0, (short) 2);
                break;

            case INS_ECHO:
                // this give us the size of the payload
                length = apdu.setIncomingAndReceive();

                //we already know the CLA and INS, we can safely ignore p1 and p2
                if (length == 0) {
                    return;
                }

                // set outgoing, set lenth, and send bytes from 5th until end.
                apdu.setOutgoing();
                apdu.setOutgoingLength(length);
                apdu.sendBytes(ISO7816.OFFSET_CDATA, length);
                break;

            default:
                // If terminal sends an INS byte we didn't handle, return error 6D 00
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
