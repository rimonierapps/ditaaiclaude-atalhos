package br.rimonier.ditaaiclaude;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * DitaAíClaude (atalhos) v4: o celular vira um TECLADO BLUETOOTH do PC.
 * Nada para instalar no computador: é só parear uma vez, como um fone.
 * A tela é a página assets/bt.html.
 */
public class MainActivity extends Activity {

    // Descritor HID de um teclado comum (report id 1: 1 byte de modificadores,
    // 1 reservado, 6 teclas; saída de 1 byte para os LEDs).
    static final byte[] DESCRITOR = {
            0x05, 0x01, 0x09, 0x06, (byte) 0xA1, 0x01, (byte) 0x85, 0x01,
            0x05, 0x07, 0x19, (byte) 0xE0, 0x29, (byte) 0xE7, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, (byte) 0x95, 0x08, (byte) 0x81, 0x02,
            (byte) 0x95, 0x01, 0x75, 0x08, (byte) 0x81, 0x01,
            (byte) 0x95, 0x05, 0x75, 0x01, 0x05, 0x08, 0x19, 0x01, 0x29, 0x05, (byte) 0x91, 0x02,
            (byte) 0x95, 0x01, 0x75, 0x03, (byte) 0x91, 0x01,
            (byte) 0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65,
            0x05, 0x07, 0x19, 0x00, 0x29, 0x65, (byte) 0x81, 0x00,
            (byte) 0xC0,
            // Mouse (report id 2): botões, X, Y e roda
            0x05, 0x01, 0x09, 0x02, (byte) 0xA1, 0x01, (byte) 0x85, 0x02,
            0x09, 0x01, (byte) 0xA1, 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x05, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, (byte) 0x95, 0x05, (byte) 0x81, 0x02,
            (byte) 0x95, 0x01, 0x75, 0x03, (byte) 0x81, 0x01,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38,
            0x15, (byte) 0x81, 0x25, 0x7F, 0x75, 0x08, (byte) 0x95, 0x03, (byte) 0x81, 0x06,
            (byte) 0xC0, (byte) 0xC0
    };

    // Layout us
    static final String[] TEXTO_US = {
        " ", "002C",
        "!", "021E",
        "#", "0220",
        "$", "0221",
        "%", "0222",
        "&", "0224",
        "'", "0034",
        "(", "0226",
        ")", "0227",
        "*", "0225",
        "+", "022E",
        ",", "0036",
        "-", "002D",
        ".", "0037",
        "/", "0038",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "0233",
        ";", "0033",
        "<", "0236",
        "=", "002E",
        ">", "0237",
        "?", "0238",
        "@", "021F",
        "A", "0204",
        "B", "0205",
        "C", "0206",
        "D", "0207",
        "E", "0208",
        "F", "0209",
        "G", "020A",
        "H", "020B",
        "I", "020C",
        "J", "020D",
        "K", "020E",
        "L", "020F",
        "M", "0210",
        "N", "0211",
        "O", "0212",
        "P", "0213",
        "Q", "0214",
        "R", "0215",
        "S", "0216",
        "T", "0217",
        "U", "0218",
        "V", "0219",
        "W", "021A",
        "X", "021B",
        "Y", "021C",
        "Z", "021D",
        "[", "002F",
        "]", "0030",
        "^", "0223",
        "_", "022D",
        "`", "0035",
        "a", "0004",
        "b", "0005",
        "c", "0006",
        "d", "0007",
        "e", "0008",
        "f", "0009",
        "g", "000A",
        "h", "000B",
        "i", "000C",
        "j", "000D",
        "k", "000E",
        "l", "000F",
        "m", "0010",
        "n", "0011",
        "o", "0012",
        "p", "0013",
        "q", "0014",
        "r", "0015",
        "s", "0016",
        "t", "0017",
        "u", "0018",
        "v", "0019",
        "w", "001A",
        "x", "001B",
        "y", "001C",
        "z", "001D",
        "{", "022F",
        "|", "0231",
        "}", "0230",
        "~", "0235"
    };

    // Layout us_intl
    static final String[] TEXTO_US_INTL = {
        " ", "002C",
        "!", "021E",
        "#", "0220",
        "$", "0221",
        "%", "0222",
        "&", "0224",
        "'", "4034",
        "(", "0226",
        ")", "0227",
        "*", "0225",
        "+", "022E",
        ",", "0036",
        "-", "002D",
        ".", "0037",
        "/", "0038",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "0233",
        ";", "0033",
        "<", "0236",
        "=", "002E",
        ">", "0237",
        "?", "0238",
        "@", "021F",
        "A", "0204",
        "B", "0205",
        "C", "0206",
        "D", "0207",
        "E", "0208",
        "F", "0209",
        "G", "020A",
        "H", "020B",
        "I", "020C",
        "J", "020D",
        "K", "020E",
        "L", "020F",
        "M", "0210",
        "N", "0211",
        "O", "0212",
        "P", "0213",
        "Q", "0214",
        "R", "0215",
        "S", "0216",
        "T", "0217",
        "U", "0218",
        "V", "0219",
        "W", "021A",
        "X", "021B",
        "Y", "021C",
        "Z", "021D",
        "[", "002F",
        "]", "0030",
        "^", "4223",
        "_", "022D",
        "`", "4035",
        "a", "0004",
        "b", "0005",
        "c", "0006",
        "d", "0007",
        "e", "0008",
        "f", "0009",
        "g", "000A",
        "h", "000B",
        "i", "000C",
        "j", "000D",
        "k", "000E",
        "l", "000F",
        "m", "0010",
        "n", "0011",
        "o", "0012",
        "p", "0013",
        "q", "0014",
        "r", "0015",
        "s", "0016",
        "t", "0017",
        "u", "0018",
        "v", "0019",
        "w", "001A",
        "x", "001B",
        "y", "001C",
        "z", "001D",
        "{", "022F",
        "|", "0231",
        "}", "0230",
        "~", "4235",
        "á", "4004",
        "à", "0035,0004",
        "â", "0223,0004",
        "ã", "0235,0004",
        "ä", "4014",
        "é", "4008",
        "è", "0035,0008",
        "ê", "0223,0008",
        "ë", "4009",
        "í", "400C",
        "ì", "0035,000C",
        "î", "0223,000C",
        "ï", "400D",
        "ó", "4012",
        "ò", "0035,0012",
        "ô", "0223,0012",
        "õ", "0235,0012",
        "ö", "4013",
        "ú", "4018",
        "ù", "0035,0018",
        "û", "0223,0018",
        "ü", "401C",
        "ç", "4036",
        "Á", "4204",
        "À", "0035,0204",
        "Â", "0223,0204",
        "Ã", "0235,0204",
        "Ä", "4214",
        "É", "4208",
        "È", "0035,0208",
        "Ê", "0223,0208",
        "Ë", "4209",
        "Í", "420C",
        "Ì", "0035,020C",
        "Î", "0223,020C",
        "Ï", "420D",
        "Ó", "4212",
        "Ò", "0035,0212",
        "Ô", "0223,0212",
        "Õ", "0235,0212",
        "Ö", "4213",
        "Ú", "4218",
        "Ù", "0035,0218",
        "Û", "0223,0218",
        "Ü", "421C",
        "Ç", "4236",
        "ñ", "4011",
        "Ñ", "4211",
        "ß", "4016"
    };

    // Layout es
    static final String[] TEXTO_ES = {
        " ", "002C",
        "!", "021E",
        "#", "4020",
        "$", "0221",
        "%", "0222",
        "&", "0223",
        "'", "002D",
        "(", "0225",
        ")", "0226",
        "*", "0230",
        "+", "0030",
        ",", "0036",
        "-", "0038",
        ".", "0037",
        "/", "0224",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "0237",
        ";", "0236",
        "<", "421D",
        "=", "0227",
        ">", "421B",
        "?", "022D",
        "@", "401F",
        "A", "0204",
        "B", "0205",
        "C", "0206",
        "D", "0207",
        "E", "0208",
        "F", "0209",
        "G", "020A",
        "H", "020B",
        "I", "020C",
        "J", "020D",
        "K", "020E",
        "L", "020F",
        "M", "0210",
        "N", "0211",
        "O", "0212",
        "P", "0213",
        "Q", "0214",
        "R", "0215",
        "S", "0216",
        "T", "0217",
        "U", "0218",
        "V", "0219",
        "W", "021A",
        "X", "021B",
        "Y", "021C",
        "Z", "021D",
        "[", "4025",
        "]", "4026",
        "^", "022F,002C",
        "_", "0238",
        "`", "002F,002C",
        "a", "0004",
        "b", "0005",
        "c", "0006",
        "d", "0007",
        "e", "0008",
        "f", "0009",
        "g", "000A",
        "h", "000B",
        "i", "000C",
        "j", "000D",
        "k", "000E",
        "l", "000F",
        "m", "0010",
        "n", "0011",
        "o", "0012",
        "p", "0013",
        "q", "0014",
        "r", "0015",
        "s", "0016",
        "t", "0017",
        "u", "0018",
        "v", "0019",
        "w", "001A",
        "x", "001B",
        "y", "001C",
        "z", "001D",
        "{", "4024",
        "|", "401E",
        "}", "4027",
        "~", "4021",
        "á", "0034,0004",
        "à", "002F,0004",
        "â", "022F,0004",
        "ã", "4033,0004",
        "ä", "0234,0004",
        "é", "0034,0008",
        "è", "002F,0008",
        "ê", "022F,0008",
        "ë", "0234,0008",
        "í", "0034,000C",
        "ì", "002F,000C",
        "î", "022F,000C",
        "ï", "0234,000C",
        "ó", "0034,0012",
        "ò", "002F,0012",
        "ô", "022F,0012",
        "õ", "4033,0012",
        "ö", "0234,0012",
        "ú", "0034,0018",
        "ù", "002F,0018",
        "û", "022F,0018",
        "ü", "0234,0018",
        "ç", "0031",
        "Á", "0034,0204",
        "À", "002F,0204",
        "Â", "022F,0204",
        "Ã", "4033,0204",
        "Ä", "0234,0204",
        "É", "0034,0208",
        "È", "002F,0208",
        "Ê", "022F,0208",
        "Ë", "0234,0208",
        "Í", "0034,020C",
        "Ì", "002F,020C",
        "Î", "022F,020C",
        "Ï", "0234,020C",
        "Ó", "0034,0212",
        "Ò", "002F,0212",
        "Ô", "022F,0212",
        "Õ", "4033,0212",
        "Ö", "0234,0212",
        "Ú", "0034,0218",
        "Ù", "002F,0218",
        "Û", "022F,0218",
        "Ü", "0234,0218",
        "Ç", "0231",
        "ñ", "0033",
        "Ñ", "0233",
        "ß", "4016"
    };

    // Layout fr
    static final String[] TEXTO_FR = {
        " ", "002C",
        "!", "0038",
        "#", "4020",
        "$", "4221",
        "%", "0234",
        "&", "001E",
        "'", "0021",
        "(", "0022",
        ")", "002D",
        "*", "0031",
        "+", "022E",
        ",", "0010",
        "-", "0023",
        ".", "0236",
        "/", "0237",
        "0", "0227",
        "1", "021E",
        "2", "021F",
        "3", "0220",
        "4", "0221",
        "5", "0222",
        "6", "0223",
        "7", "0224",
        "8", "0225",
        "9", "0226",
        ":", "0037",
        ";", "0036",
        "<", "421A",
        "=", "002E",
        ">", "421B",
        "?", "0210",
        "@", "4027",
        "A", "0214",
        "B", "0205",
        "C", "0206",
        "D", "0207",
        "E", "0208",
        "F", "0209",
        "G", "020A",
        "H", "020B",
        "I", "020C",
        "J", "020D",
        "K", "020E",
        "L", "020F",
        "M", "0233",
        "N", "0211",
        "O", "0212",
        "P", "0213",
        "Q", "0204",
        "R", "0215",
        "S", "0216",
        "T", "0217",
        "U", "0218",
        "V", "0219",
        "W", "021D",
        "X", "021B",
        "Y", "021C",
        "Z", "021A",
        "[", "4022",
        "]", "402D",
        "^", "4026",
        "_", "0025",
        "`", "4024",
        "a", "0014",
        "b", "0005",
        "c", "0006",
        "d", "0007",
        "e", "0008",
        "f", "0009",
        "g", "000A",
        "h", "000B",
        "i", "000C",
        "j", "000D",
        "k", "000E",
        "l", "000F",
        "m", "0033",
        "n", "0011",
        "o", "0012",
        "p", "0013",
        "q", "0004",
        "r", "0015",
        "s", "0016",
        "t", "0017",
        "u", "0018",
        "v", "0019",
        "w", "001D",
        "x", "001B",
        "y", "001C",
        "z", "001A",
        "{", "4021",
        "|", "4023",
        "}", "402E",
        "~", "401F",
        "á", "4010,0014",
        "à", "0027",
        "â", "002F,0014",
        "ä", "022F,0014",
        "é", "001F",
        "è", "0024",
        "ê", "002F,0008",
        "ë", "022F,0008",
        "í", "4010,000C",
        "ì", "4031,000C",
        "î", "002F,000C",
        "ï", "022F,000C",
        "ó", "4010,0012",
        "ò", "4031,0012",
        "ô", "002F,0012",
        "ö", "022F,0012",
        "ú", "4010,0018",
        "ù", "0034",
        "û", "002F,0018",
        "ü", "022F,0018",
        "ç", "0026",
        "Á", "4010,0214",
        "À", "4031,0214",
        "Â", "002F,0214",
        "Ä", "022F,0214",
        "É", "4010,0208",
        "È", "4031,0208",
        "Ê", "002F,0208",
        "Ë", "022F,0208",
        "Í", "4010,020C",
        "Ì", "4031,020C",
        "Î", "002F,020C",
        "Ï", "022F,020C",
        "Ó", "4010,0212",
        "Ò", "4031,0212",
        "Ô", "002F,0212",
        "Ö", "022F,0212",
        "Ú", "4010,0218",
        "Ù", "4031,0218",
        "Û", "002F,0218",
        "Ü", "022F,0218",
        "Ç", "4010,0206",
        "ß", "4016"
    };

    // Layout de
    static final String[] TEXTO_DE = {
        " ", "002C",
        "!", "021E",
        "#", "0031",
        "$", "0221",
        "%", "0222",
        "&", "0223",
        "'", "0231",
        "(", "0225",
        ")", "0226",
        "*", "0230",
        "+", "0030",
        ",", "0036",
        "-", "0038",
        ".", "0037",
        "/", "0224",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "0237",
        ";", "0236",
        "<", "0064",
        "=", "0227",
        ">", "0264",
        "?", "022D",
        "@", "4014",
        "A", "0204",
        "B", "0205",
        "C", "0206",
        "D", "0207",
        "E", "0208",
        "F", "0209",
        "G", "020A",
        "H", "020B",
        "I", "020C",
        "J", "020D",
        "K", "020E",
        "L", "020F",
        "M", "0210",
        "N", "0211",
        "O", "0212",
        "P", "0213",
        "Q", "0214",
        "R", "0215",
        "S", "0216",
        "T", "0217",
        "U", "0218",
        "V", "0219",
        "W", "021A",
        "X", "021B",
        "Y", "021D",
        "Z", "021C",
        "[", "4025",
        "]", "4026",
        "^", "0035,002C",
        "_", "0238",
        "`", "022E,002C",
        "a", "0004",
        "b", "0005",
        "c", "0006",
        "d", "0007",
        "e", "0008",
        "f", "0009",
        "g", "000A",
        "h", "000B",
        "i", "000C",
        "j", "000D",
        "k", "000E",
        "l", "000F",
        "m", "0010",
        "n", "0011",
        "o", "0012",
        "p", "0013",
        "q", "0014",
        "r", "0015",
        "s", "0016",
        "t", "0017",
        "u", "0018",
        "v", "0019",
        "w", "001A",
        "x", "001B",
        "y", "001D",
        "z", "001C",
        "{", "4024",
        "|", "4064",
        "}", "4027",
        "~", "4030",
        "á", "002E,0004",
        "à", "022E,0004",
        "â", "0035,0004",
        "ä", "0034",
        "é", "002E,0008",
        "è", "022E,0008",
        "ê", "0035,0008",
        "ë", "402F,0008",
        "í", "002E,000C",
        "ì", "022E,000C",
        "î", "0035,000C",
        "ï", "402F,000C",
        "ó", "002E,0012",
        "ò", "022E,0012",
        "ô", "0035,0012",
        "ö", "0033",
        "ú", "002E,0018",
        "ù", "022E,0018",
        "û", "0035,0018",
        "ü", "002F",
        "ç", "002E,0006",
        "Á", "002E,0204",
        "À", "022E,0204",
        "Â", "0035,0204",
        "Ä", "0234",
        "É", "002E,0208",
        "È", "022E,0208",
        "Ê", "0035,0208",
        "Ë", "402F,0208",
        "Í", "002E,020C",
        "Ì", "022E,020C",
        "Î", "0035,020C",
        "Ï", "402F,020C",
        "Ó", "002E,0212",
        "Ò", "022E,0212",
        "Ô", "0035,0212",
        "Ö", "0233",
        "Ú", "002E,0218",
        "Ù", "022E,0218",
        "Û", "0035,0218",
        "Ü", "022F",
        "Ç", "002E,0206",
        "ß", "002D"
    };

    static final String[] TEXTO_BR_THINKPAD = {
        " ", "002C",
        "!", "021E",
        "#", "0220",
        "$", "0221",
        "%", "0222",
        "&", "0224",
        "'", "0035",
        "(", "0226",
        ")", "0227",
        "*", "0225",
        "+", "022E",
        ",", "0036",
        "-", "002D",
        ".", "0037",
        "/", "4014",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "0238",
        ";", "0038",
        "<", "421D",
        "=", "002E",
        ">", "421B",
        "?", "401A",
        "@", "021F",
        "A", "0204",
        "B", "0205",
        "C", "0206",
        "D", "0207",
        "E", "0208",
        "F", "0209",
        "G", "020A",
        "H", "020B",
        "I", "020C",
        "J", "020D",
        "K", "020E",
        "L", "020F",
        "M", "0210",
        "N", "0211",
        "O", "0212",
        "P", "0213",
        "Q", "0214",
        "R", "0215",
        "S", "0216",
        "T", "0217",
        "U", "0218",
        "V", "0219",
        "W", "021A",
        "X", "021B",
        "Y", "021C",
        "Z", "021D",
        "[", "4025",
        "]", "4026",
        "^", "4234",
        "_", "022D",
        "`", "422F",
        "a", "0004",
        "b", "0005",
        "c", "0006",
        "d", "0007",
        "e", "0008",
        "f", "0009",
        "g", "000A",
        "h", "000B",
        "i", "000C",
        "j", "000D",
        "k", "000E",
        "l", "000F",
        "m", "0010",
        "n", "0011",
        "o", "0012",
        "p", "0013",
        "q", "0014",
        "r", "0015",
        "s", "0016",
        "t", "0017",
        "u", "0018",
        "v", "0019",
        "w", "001A",
        "x", "001B",
        "y", "001C",
        "z", "001D",
        "{", "4024",
        "|", "0264",
        "}", "4027",
        "~", "4034",
        "á", "002F,0004",
        "à", "022F,0004",
        "â", "0234,0004",
        "ã", "0034,0004",
        "ä", "0223,0004",
        "é", "002F,0008",
        "è", "022F,0008",
        "ê", "0234,0008",
        "ë", "0223,0008",
        "í", "002F,000C",
        "ì", "022F,000C",
        "î", "0234,000C",
        "ï", "0223,000C",
        "ó", "002F,0012",
        "ò", "022F,0012",
        "ô", "0234,0012",
        "õ", "0034,0012",
        "ö", "0223,0012",
        "ú", "002F,0018",
        "ù", "022F,0018",
        "û", "0234,0018",
        "ü", "0223,0018",
        "ç", "0033",
        "Á", "002F,0204",
        "À", "022F,0204",
        "Â", "0234,0204",
        "Ã", "0034,0204",
        "Ä", "0223,0204",
        "É", "002F,0208",
        "È", "022F,0208",
        "Ê", "0234,0208",
        "Ë", "0223,0208",
        "Í", "002F,020C",
        "Ì", "022F,020C",
        "Î", "0234,020C",
        "Ï", "0223,020C",
        "Ó", "002F,0212",
        "Ò", "022F,0212",
        "Ô", "0234,0212",
        "Õ", "0034,0212",
        "Ö", "0223,0212",
        "Ú", "002F,0218",
        "Ù", "022F,0218",
        "Û", "0234,0218",
        "Ü", "0223,0218",
        "Ç", "0233",
        "ñ", "0034,0011",
        "Ñ", "0034,0211",
        "ß", "4016"
    };

    static final String[] TEXTO_BR_NATIVO = {
        " ", "002C",
        "!", "021E",
        "#", "0220",
        "$", "0221",
        "%", "0222",
        "&", "0224",
        "'", "0031",
        "(", "0226",
        ")", "0227",
        "*", "0225",
        "+", "0235",
        ",", "001A",
        "-", "0030",
        ".", "0008",
        "/", "0014",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "0264",
        ";", "0064",
        "<", "021A",
        "=", "0035",
        ">", "0208",
        "?", "0214",
        "@", "021F",
        "A", "0207",
        "B", "0219",
        "C", "0212",
        "D", "020D",
        "E", "0216",
        "F", "0237",
        "G", "0236",
        "H", "0215",
        "I", "0204",
        "J", "0206",
        "K", "0205",
        "L", "0218",
        "M", "020B",
        "N", "0233",
        "O", "0209",
        "P", "0213",
        "Q", "0211",
        "R", "020F",
        "S", "020E",
        "T", "020C",
        "U", "020A",
        "V", "0210",
        "W", "021C",
        "X", "0217",
        "Y", "021D",
        "Z", "0238",
        "[", "002D",
        "]", "002E",
        "^", "422F",
        "_", "0230",
        "`", "4234",
        "a", "0007",
        "b", "0019",
        "c", "0012",
        "d", "000D",
        "e", "0016",
        "f", "0037",
        "g", "0036",
        "h", "0015",
        "i", "0004",
        "j", "0006",
        "k", "0005",
        "l", "0018",
        "m", "000B",
        "n", "0033",
        "o", "0009",
        "p", "0013",
        "q", "0011",
        "r", "000F",
        "s", "000E",
        "t", "000C",
        "u", "000A",
        "v", "0010",
        "w", "001C",
        "x", "0017",
        "y", "001D",
        "z", "0038",
        "{", "022D",
        "|", "421B",
        "}", "022E",
        "~", "402F",
        "á", "0034,0007",
        "à", "0234,0007",
        "â", "022F,0007",
        "ã", "002F,0007",
        "ä", "0223,0007",
        "é", "0034,0016",
        "è", "0234,0016",
        "ê", "022F,0016",
        "ë", "0223,0016",
        "í", "0034,0004",
        "ì", "0234,0004",
        "î", "022F,0004",
        "ï", "0223,0004",
        "ó", "0034,0009",
        "ò", "0234,0009",
        "ô", "022F,0009",
        "õ", "002F,0009",
        "ö", "0223,0009",
        "ú", "0034,000A",
        "ù", "0234,000A",
        "û", "022F,000A",
        "ü", "0223,000A",
        "ç", "001B",
        "Á", "0034,0207",
        "À", "0234,0207",
        "Â", "022F,0207",
        "Ã", "002F,0207",
        "Ä", "0223,0207",
        "É", "0034,0216",
        "È", "0234,0216",
        "Ê", "022F,0216",
        "Ë", "0223,0216",
        "Í", "0034,0204",
        "Ì", "0234,0204",
        "Î", "022F,0204",
        "Ï", "0223,0204",
        "Ó", "0034,0209",
        "Ò", "0234,0209",
        "Ô", "022F,0209",
        "Õ", "002F,0209",
        "Ö", "0223,0209",
        "Ú", "0034,020A",
        "Ù", "0234,020A",
        "Û", "022F,020A",
        "Ü", "0223,020A",
        "Ç", "021B",
        "ñ", "002F,0033",
        "Ñ", "002F,0233",
        "ß", "400E"
    };

    static final String[] TEXTO_BR_NATIVO_US = {
        " ", "002C",
        "!", "021E",
        "#", "0220",
        "$", "0221",
        "%", "0222",
        "&", "0224",
        "'", "0031",
        "(", "0226",
        ")", "0227",
        "*", "0225",
        "+", "0235",
        ",", "001A",
        "-", "0030",
        ".", "0008",
        "/", "0014",
        "0", "0027",
        "1", "001E",
        "2", "001F",
        "3", "0020",
        "4", "0021",
        "5", "0022",
        "6", "0023",
        "7", "0024",
        "8", "0025",
        "9", "0026",
        ":", "021B",
        ";", "001B",
        "<", "021A",
        "=", "0035",
        ">", "0208",
        "?", "0214",
        "@", "021F",
        "A", "0207",
        "B", "0219",
        "C", "0212",
        "D", "020D",
        "E", "0216",
        "F", "0237",
        "G", "0236",
        "H", "0215",
        "I", "0204",
        "J", "0206",
        "K", "0205",
        "L", "0218",
        "M", "020B",
        "N", "0233",
        "O", "0209",
        "P", "0213",
        "Q", "0211",
        "R", "020F",
        "S", "020E",
        "T", "020C",
        "U", "020A",
        "V", "0210",
        "W", "021C",
        "X", "0217",
        "Y", "021D",
        "Z", "0238",
        "[", "002D",
        "]", "002E",
        "^", "422F",
        "_", "0230",
        "`", "4234",
        "a", "0007",
        "b", "0019",
        "c", "0012",
        "d", "000D",
        "e", "0016",
        "f", "0037",
        "g", "0036",
        "h", "0015",
        "i", "0004",
        "j", "0006",
        "k", "0005",
        "l", "0018",
        "m", "000B",
        "n", "0033",
        "o", "0009",
        "p", "0013",
        "q", "0011",
        "r", "000F",
        "s", "000E",
        "t", "000C",
        "u", "000A",
        "v", "0010",
        "w", "001C",
        "x", "0017",
        "y", "001D",
        "z", "0038",
        "{", "022D",
        "|", "421B",
        "}", "022E",
        "~", "402F",
        "á", "0034,0007",
        "à", "0234,0007",
        "â", "022F,0007",
        "ã", "002F,0007",
        "ä", "0223,0007",
        "é", "0034,0016",
        "è", "0234,0016",
        "ê", "022F,0016",
        "ë", "0223,0016",
        "í", "0034,0004",
        "ì", "0234,0004",
        "î", "022F,0004",
        "ï", "0223,0004",
        "ó", "0034,0009",
        "ò", "0234,0009",
        "ô", "022F,0009",
        "õ", "002F,0009",
        "ö", "0223,0009",
        "ú", "0034,000A",
        "ù", "0234,000A",
        "û", "022F,000A",
        "ü", "0223,000A",
        "ç", "401D",
        "Á", "0034,0207",
        "À", "0234,0207",
        "Â", "022F,0207",
        "Ã", "002F,0207",
        "Ä", "0223,0207",
        "É", "0034,0216",
        "È", "0234,0216",
        "Ê", "022F,0216",
        "Ë", "0223,0216",
        "Í", "0034,0204",
        "Ì", "0234,0204",
        "Î", "022F,0204",
        "Ï", "0223,0204",
        "Ó", "0034,0209",
        "Ò", "0234,0209",
        "Ô", "022F,0209",
        "Õ", "002F,0209",
        "Ö", "0223,0209",
        "Ú", "0034,020A",
        "Ù", "0234,020A",
        "Û", "022F,020A",
        "Ü", "0223,020A",
        "Ç", "421D",
        "ñ", "002F,0033",
        "Ñ", "002F,0233",
        "ß", "400E"
    };


    // Caractere -> sequência de teclas no layout ABNT2 do PC (teclas mortas
    // para acentos). Cada passo é modificadores+tecla em hexadecimal.
    static final String[] TEXTO_BR = {
                " ", "002C",
                "!", "021E",
                "#", "0220",
                "$", "0221",
                "%", "0222",
                "&", "0224",
                "'", "0035",
                "(", "0226",
                ")", "0227",
                "*", "0225",
                "+", "022E",
                ",", "0036",
                "-", "002D",
                ".", "0037",
                "/", "4014",
                "0", "0027",
                "1", "001E",
                "2", "001F",
                "3", "0020",
                "4", "0021",
                "5", "0022",
                "6", "0023",
                "7", "0024",
                "8", "0025",
                "9", "0026",
                ":", "0238",
                ";", "0038",
                "<", "421D",
                "=", "002E",
                ">", "421B",
                "?", "401A",
                "@", "021F",
                "A", "0204",
                "B", "0205",
                "C", "0206",
                "D", "0207",
                "E", "0208",
                "F", "0209",
                "G", "020A",
                "H", "020B",
                "I", "020C",
                "J", "020D",
                "K", "020E",
                "L", "020F",
                "M", "0210",
                "N", "0211",
                "O", "0212",
                "P", "0213",
                "Q", "0214",
                "R", "0215",
                "S", "0216",
                "T", "0217",
                "U", "0218",
                "V", "0219",
                "W", "021A",
                "X", "021B",
                "Y", "021C",
                "Z", "021D",
                "[", "4025",
                "\\", "402D",
                "]", "4026",
                "^", "4234",
                "_", "022D",
                "`", "422F",
                "a", "0004",
                "b", "0005",
                "c", "0006",
                "d", "0007",
                "e", "0008",
                "f", "0009",
                "g", "000A",
                "h", "000B",
                "i", "000C",
                "j", "000D",
                "k", "000E",
                "l", "000F",
                "m", "0010",
                "n", "0011",
                "o", "0012",
                "p", "0013",
                "q", "0014",
                "r", "0015",
                "s", "0016",
                "t", "0017",
                "u", "0018",
                "v", "0019",
                "w", "001A",
                "x", "001B",
                "y", "001C",
                "z", "001D",
                "{", "4024",
                "|", "0264",
                "}", "4027",
                "~", "4034",
                "á", "002F,0004",
                "à", "022F,0004",
                "â", "0234,0004",
                "ã", "0034,0004",
                "ä", "0223,0004",
                "é", "002F,0008",
                "è", "022F,0008",
                "ê", "0234,0008",
                "ë", "0223,0008",
                "í", "002F,000C",
                "ì", "022F,000C",
                "î", "0234,000C",
                "ï", "0223,000C",
                "ó", "002F,0012",
                "ò", "022F,0012",
                "ô", "0234,0012",
                "õ", "0034,0012",
                "ö", "0223,0012",
                "ú", "002F,0018",
                "ù", "022F,0018",
                "û", "0234,0018",
                "ü", "0223,0018",
                "ç", "0033",
                "Á", "002F,0204",
                "À", "022F,0204",
                "Â", "0234,0204",
                "Ã", "0034,0204",
                "Ä", "0223,0204",
                "É", "002F,0208",
                "È", "022F,0208",
                "Ê", "0234,0208",
                "Ë", "0223,0208",
                "Í", "002F,020C",
                "Ì", "022F,020C",
                "Î", "0234,020C",
                "Ï", "0223,020C",
                "Ó", "002F,0212",
                "Ò", "022F,0212",
                "Ô", "0234,0212",
                "Õ", "0034,0212",
                "Ö", "0223,0212",
                "Ú", "002F,0218",
                "Ù", "022F,0218",
                "Û", "0234,0218",
                "Ü", "0223,0218",
                "Ç", "0233"
    };
    static final java.util.Map<String, int[][]> TEXTO = new java.util.HashMap<>();

    static void montarTabela(String[] origem) {
        TEXTO.clear();
        for (int i = 0; i + 1 < origem.length; i += 2) {
            String[] passos = origem[i + 1].split(",");
            int[][] seq = new int[passos.length][2];
            for (int p = 0; p < passos.length; p++) {
                seq[p][0] = Integer.parseInt(passos[p].substring(0, 2), 16);
                seq[p][1] = Integer.parseInt(passos[p].substring(2, 4), 16);
            }
            TEXTO.put(origem[i], seq);
        }
    }

    static {
        montarTabela(TEXTO_BR);
    }

    /** Troca a tabela de digitação conforme o layout do PC. */
    void trocarLayout(String nome) {
        String n = nome == null ? "br" : nome;
        String[] tabela;
        switch (n) {
            case "us": tabela = TEXTO_US; break;
            case "us_intl": tabela = TEXTO_US_INTL; break;
            case "es": tabela = TEXTO_ES; break;
            case "fr": tabela = TEXTO_FR; break;
            case "de": tabela = TEXTO_DE; break;
            case "br_thinkpad": tabela = TEXTO_BR_THINKPAD; break;
            case "br_nativo": tabela = TEXTO_BR_NATIVO; break;
            case "br_nativo_us": tabela = TEXTO_BR_NATIVO_US; break;
            default: n = "br"; tabela = TEXTO_BR; break;
        }
        montarTabela(tabela);
        prefs.edit().putString("layout", n).apply();
        status("ok", "Layout do teclado: " + n);
    }

    /** Tela visível no momento; o botão flutuante fala com ela. */
    static volatile MainActivity naFrente;

    WebView web;
    SharedPreferences prefs;
    BluetoothAdapter adaptador;
    volatile BluetoothHidDevice hid;
    volatile BluetoothDevice pc;
    volatile boolean registrado;
    String ultimoTipo = "aviso", ultimoTexto = "Iniciando…";

    final Handler ui = new Handler(Looper.getMainLooper());

    final android.content.BroadcastReceiver btEstado = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (!BluetoothAdapter.ACTION_STATE_CHANGED.equals(i.getAction())) return;
            int estado = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1);
            if (estado == BluetoothAdapter.STATE_ON) {
                status("aviso", "Bluetooth ligado; preparando o teclado…");
                prepararFala();
        iniciarVigiaTeclas();
        iniciarBluetooth();
            } else if (estado == BluetoothAdapter.STATE_OFF) {
                status("erro", "Bluetooth desligado. Ligue para reconectar.");
            }
        }
    };

    // Ditado por voz (botão Segurar Linux)
    android.speech.SpeechRecognizer fala;
    volatile boolean ouvindo;
    volatile boolean falaCancelada;
    int tentativasReconexao;
    final ExecutorService fila = Executors.newSingleThreadExecutor();
    final ExecutorService callbacks = Executors.newSingleThreadExecutor();

    // estado atual do "teclado"
    int modificadores = 0;
    final List<Integer> teclas = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFF11161D);
        getWindow().setNavigationBarColor(0xFF11161D);
        prefs = getSharedPreferences("bt", MODE_PRIVATE);
        trocarLayout(prefs.getString("layout", "br"));
        velocidadeDigitar = prefs.getInt("velocidade", 6);
        try {
            registerReceiver(btEstado, new android.content.IntentFilter(
                    BluetoothAdapter.ACTION_STATE_CHANGED));
        } catch (Exception ignorado) { }

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#11161D"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.setHapticFeedbackEnabled(false);
        web.setLongClickable(false);
        web.setOnLongClickListener(v -> true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                status(ultimoTipo, ultimoTexto);
            }
        });
        web.addJavascriptInterface(new Ponte(), "Android");
        web.loadUrl("file:///android_asset/bt.html");
        setContentView(web);

        pedirPermissoes();
    }

    // ------------------------------------------------------------ permissões
    void pedirPermissoes() {
        if (Build.VERSION.SDK_INT >= 31) {
            List<String> faltam = new ArrayList<>();
            List<String> pedir = new ArrayList<>();
            pedir.add(Manifest.permission.BLUETOOTH_CONNECT);
            pedir.add(Manifest.permission.BLUETOOTH_ADVERTISE);
            pedir.add(Manifest.permission.RECORD_AUDIO);
            if (Build.VERSION.SDK_INT >= 33) pedir.add(Manifest.permission.POST_NOTIFICATIONS);
            for (String p : pedir) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) faltam.add(p);
            }
            if (!faltam.isEmpty()) {
                status("aviso", "Permita o acesso ao Bluetooth");
                requestPermissions(faltam.toArray(new String[0]), 1);
                return;
            }
        }
        prepararFala();
        iniciarVigiaTeclas();
        iniciarBluetooth();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 2) {
            status("aviso", "Microfone liberado. Segure o botão vermelho de novo.");
            return;
        }
        for (int r : res) {
            if (r != PackageManager.PERMISSION_GRANTED) {
                status("erro", "Sem permissão de Bluetooth o app não funciona. Abra de novo e permita.");
                return;
            }
        }
        prepararFala();
        iniciarVigiaTeclas();
        iniciarBluetooth();
    }

    // ------------------------------------------------------------ bluetooth
    void iniciarBluetooth() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        adaptador = bm != null ? bm.getAdapter() : null;
        if (adaptador == null) {
            status("erro", "Este celular não tem Bluetooth.");
            return;
        }
        if (!adaptador.isEnabled()) {
            status("erro", "Ligue o Bluetooth do celular e abra o app de novo.");
            try { startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)); } catch (Exception ignorado) { }
            return;
        }
        status("aviso", "Preparando o teclado Bluetooth…");
        boolean ok = adaptador.getProfileProxy(this, new BluetoothProfile.ServiceListener() {
            @Override
            public void onServiceConnected(int perfil, BluetoothProfile proxy) {
                hid = (BluetoothHidDevice) proxy;
                registrar();
            }

            @Override
            public void onServiceDisconnected(int perfil) {
                hid = null;
                registrado = false;
                pc = null;
                status("erro", "O Bluetooth do celular desligou o modo teclado.");
            }
        }, BluetoothProfile.HID_DEVICE);
        if (!ok) {
            status("erro", "Este celular não permite virar teclado Bluetooth (perfil HID bloqueado pelo fabricante).");
            return;
        }
        ui.postDelayed(() -> {
            if (hid == null) status("erro", "Este celular não respondeu ao modo teclado Bluetooth (HID). Talvez o fabricante tenha bloqueado.");
        }, 5000);
    }

    void registrar() {
        try {
            BluetoothHidDeviceAppSdpSettings sdp = new BluetoothHidDeviceAppSdpSettings(
                    "DitaAiClaude", "Teclado de atalhos do Claude", "rimonierapps",
                    BluetoothHidDevice.SUBCLASS1_KEYBOARD, DESCRITOR);
            boolean ok = hid.registerApp(sdp, null, null, callbacks, retorno);
            if (!ok) {
                status("erro", "O celular recusou o modo teclado. Feche outros apps de teclado/mouse Bluetooth e abra de novo.");
            } else {
                iniciarServico();
            }
        } catch (SecurityException e) {
            status("erro", "Sem permissão de Bluetooth.");
        }
    }

    final BluetoothHidDevice.Callback retorno = new BluetoothHidDevice.Callback() {
        @Override
        public void onAppStatusChanged(BluetoothDevice ligado, boolean reg) {
            registrado = reg;
            if (!reg) {
                pc = null;
                status("erro", "Modo teclado desligado. Abra o app de novo.");
                return;
            }
            if (ligado != null) {
                pc = ligado;
                status("ok", "Conectado: " + nome(ligado));
            } else {
                conectarSalvo();
            }
        }

        @Override
        public void onConnectionStateChanged(BluetoothDevice d, int estado) {
            if (estado == BluetoothProfile.STATE_CONNECTED) {
                pc = d;
                tentativasReconexao = 0;
                try { for (int i = 0; i < 4; i++) { enviarRaw(0, 0); pausa(40); } } catch (Exception ignorado) { }
                prefs.edit().putString("pc", d.getAddress()).apply();
                status("ok", "Conectado: " + nome(d));
            } else if (estado == BluetoothProfile.STATE_CONNECTING) {
                status("aviso", "Conectando a " + nome(d) + "…");
            } else if (estado == BluetoothProfile.STATE_DISCONNECTED) {
                if (pc != null && pc.equals(d)) pc = null;
                if (pc == null) {
                    status("aviso", "Desconectado de " + nome(d) + ". Reconectando…");
                    agendarReconexao();
                }
            }
        }

        @Override
        public void onGetReport(BluetoothDevice d, byte tipo, byte id, int tamanho) {
            try { hid.replyReport(d, tipo, id, new byte[8]); } catch (Exception ignorado) { }
        }

        @Override
        public void onSetReport(BluetoothDevice d, byte tipo, byte id, byte[] dados) {
            try { hid.reportError(d, BluetoothHidDevice.ERROR_RSP_SUCCESS); } catch (Exception ignorado) { }
        }
    };

    void conectarSalvo() {
        String end = prefs.getString("pc", "");
        if (end.isEmpty() || hid == null) {
            status("aviso", "Pronto. Falta parear com o PC: toque em ⚙.");
            return;
        }
        try {
            BluetoothDevice d = adaptador.getRemoteDevice(end);
            status("aviso", "Conectando a " + nome(d) + "…");
            hid.connect(d);
        } catch (Exception e) {
            status("aviso", "Toque em ⚙ para conectar ao PC.");
        }
    }

    String nome(BluetoothDevice d) {
        try {
            String n = d.getName();
            return n != null ? n : d.getAddress();
        } catch (SecurityException e) {
            return d.getAddress();
        }
    }

    // ------------------------------------------------------------ teclas
    /** Devolve {modificador, tecla} no padrão HID. */
    static int[] codigo(String nome) {
        String n = nome.trim().toLowerCase();
        switch (n) {
            case "ctrl": case "ctrl_l": case "control": return new int[]{0x01, 0};
            case "shift": case "shift_l": return new int[]{0x02, 0};
            case "alt": case "alt_l": return new int[]{0x04, 0};
            case "cmd": case "win": case "super": return new int[]{0x08, 0};
            case "ctrl_r": return new int[]{0x10, 0};
            case "shift_r": return new int[]{0x20, 0};
            case "alt_gr": case "alt_r": return new int[]{0x40, 0};
            case "enter": return new int[]{0, 0x28};
            case "esc": return new int[]{0, 0x29};
            case "backspace": return new int[]{0, 0x2A};
            case "tab": return new int[]{0, 0x2B};
            case "space": return new int[]{0, 0x2C};
            case "caps_lock": return new int[]{0, 0x39};
            case "delete": return new int[]{0, 0x4C};
            case "right": return new int[]{0, 0x4F};
            case "left": return new int[]{0, 0x50};
            case "down": return new int[]{0, 0x51};
            case "up": return new int[]{0, 0x52};
            case "comma": case ",": return new int[]{0, 0x36};
        }
        if (n.length() == 1) {
            char c = n.charAt(0);
            if (c >= 'a' && c <= 'z') return new int[]{0, 0x04 + (c - 'a')};
            if (c >= '1' && c <= '9') return new int[]{0, 0x1E + (c - '1')};
            if (c == '0') return new int[]{0, 0x27};
        }
        if (n.startsWith("f")) {
            try {
                int f = Integer.parseInt(n.substring(1));
                if (f >= 1 && f <= 12) return new int[]{0, 0x3A + f - 1};
            } catch (NumberFormatException ignorado) { }
        }
        return new int[]{0, 0};
    }

    /** Relatório cru de uma tecla com modificadores, sem mexer no estado global. */
    /** Relatório de mouse (report id 2): botões, dx, dy, roda. */
    boolean enviarMouse(int botoes, int dx, int dy, int roda) {
        BluetoothDevice d = pc;
        BluetoothHidDevice h = hid;
        if (d == null || h == null) return false;
        int bx = Math.max(-127, Math.min(127, dx));
        int by = Math.max(-127, Math.min(127, dy));
        int br = Math.max(-127, Math.min(127, roda));
        byte[] r = new byte[]{(byte) botoes, (byte) bx, (byte) by, (byte) br};
        try {
            return h.sendReport(d, 2, r);
        } catch (SecurityException e) {
            return false;
        }
    }

    android.os.PowerManager.WakeLock travaCpu;
    int velocidadeDigitar = 6;
    volatile boolean digitando = false;
    volatile long ultimoReporte = 0;

    /** Mantém a CPU acordada enquanto o texto é enviado, mesmo em segundo plano. */
    void segurarCpu(boolean ligar) {
        try {
            if (travaCpu == null) {
                android.os.PowerManager pm =
                        (android.os.PowerManager) getSystemService(POWER_SERVICE);
                travaCpu = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "ditaai:envio");
                travaCpu.setReferenceCounted(false);
            }
            if (ligar) {
                if (!travaCpu.isHeld()) travaCpu.acquire(300000);
            } else if (travaCpu.isHeld()) {
                travaCpu.release();
            }
        } catch (Exception ignorado) { }
    }

    boolean enviarRaw(int mods, int usage) {
        ultimoReporte = System.currentTimeMillis();
        BluetoothDevice d = pc;
        BluetoothHidDevice h = hid;
        if (d == null || h == null) return false;
        byte[] r = new byte[8];
        r[0] = (byte) mods;
        if (usage != 0) r[2] = (byte) usage;
        try {
            return h.sendReport(d, 1, r);
        } catch (SecurityException e) {
            return false;
        }
    }

    boolean enviar() {
        BluetoothDevice d = pc;
        BluetoothHidDevice h = hid;
        if (d == null || h == null) return false;
        byte[] r = new byte[8];
        r[0] = (byte) modificadores;
        for (int i = 0; i < teclas.size() && i < 6; i++) r[2 + i] = (byte) (int) teclas.get(i);
        try {
            return h.sendReport(d, 1, r);
        } catch (SecurityException e) {
            return false;
        }
    }

    void pausa(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignorado) { }
    }

    void apertar(String combo) {
        for (String p : combo.split("\\+")) {
            int[] k = codigo(p);
            if (k[0] != 0) modificadores |= k[0];
            else if (k[1] != 0 && !teclas.contains(k[1])) teclas.add(k[1]);
            enviar();
            pausa(15);
        }
    }

    void soltar(String combo) {
        String[] partes = combo.split("\\+");
        for (int i = partes.length - 1; i >= 0; i--) {
            int[] k = codigo(partes[i]);
            if (k[0] != 0) modificadores &= ~k[0];
            else teclas.remove(Integer.valueOf(k[1]));
            enviar();
            pausa(15);
        }
    }

    void soltarTudo() {
        fila.execute(() -> {
            modificadores = 0;
            teclas.clear();
            enviar();
        });
    }

    // ------------------------------------------------------------ tela
    void status(String tipo, String texto) {
        ultimoTipo = tipo;
        ultimoTexto = texto;
        ui.post(() -> {
            if (web != null) web.evaluateJavascript("window.sefStatus && window.sefStatus("
                    + JSONObject.quote(tipo) + "," + JSONObject.quote(texto) + ")", null);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        naFrente = this;
        Intent chegada = getIntent();
        if (chegada != null && chegada.getBooleanExtra("ditar", false)) {
            chegada.removeExtra("ditar");
            ui.postDelayed(() -> {
                if (naFrente == this && !segurando) iniciarFala(true);
            }, 400);
        }
        if (registrado && pc == null) conectarSalvo();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
    }

    /** Modo toque: um toque começa a ouvir, o seguinte envia. */
    void alternarDitadoCelular() {
        if (segurando) pararFala(true);
        else iniciarFala(true);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (naFrente == this) naFrente = null;
        // sair do app cancela o ditado em andamento (não envia texto parcial)
        if (segurando || ouvindo) {
            try { pararFala(false); } catch (Exception ignorado) { }
        }
        soltarTudo(); // nunca deixa tecla presa
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(btEstado); } catch (Exception ignorado) { }
        try {
            if (hid != null) {
                if (registrado) hid.unregisterApp();
                adaptador.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid);
            }
        } catch (Exception ignorado) { }
    }

    long ultimoVoltar;

    @Override
    public void onBackPressed() {
        try {
            web.evaluateJavascript("(window.sefVoltar ? window.sefVoltar() : false) === true", valor -> {
                if (!"true".equals(valor)) sairComDoisToques();
            });
        } catch (Exception e) {
            sairComDoisToques();
        }
    }

    /** Primeiro Voltar avisa; segundo, em até 2 s, sai do app. */
    void sairComDoisToques() {
        long agora = System.currentTimeMillis();
        if (agora - ultimoVoltar < 2000) {
            moveTaskToBack(true);
            return;
        }
        ultimoVoltar = agora;
        status("aviso", "Toque em Voltar de novo para sair.");
    }

    // ------------------------------------------------------------ serviço
    void iniciarServico() {
        try {
            Intent i = new Intent(this, ServicoTeclado.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        } catch (Exception ignorado) { }
    }

    /** Tenta reconectar sozinho, com espera crescente. */
    void agendarReconexao() {
        final String end = prefs.getString("pc", "");
        if (end.isEmpty()) return;
        tentativasReconexao++;
        long espera = tentativasReconexao <= 8 ? 5000L : 30000L;
        ui.postDelayed(() -> {
            if (hid == null || !registrado || pc != null) return;
            try {
                BluetoothDevice d = adaptador.getRemoteDevice(end);
                status("aviso", "Reconectando… (tentativa " + tentativasReconexao + ")");
                hid.connect(d);
            } catch (Exception ignorado) { }
            agendarReconexao();
        }, espera);
    }

    // ------------------------------------------------------------ voz
    String acumulado = "";
    String ultimoParcial = "";
    volatile boolean segurando;
    volatile boolean jaEnviado;
    // destino do ditado atual: false = PC, true = IAs no celular
    volatile boolean paraCelular;
    int sessaoFala;

    Intent intencaoEscuta() {
        Intent i = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        // tolerância maior: não finaliza no meio da frase por uma pausa curta
        i.putExtra("android.speech.extras.SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS", 2500L);
        i.putExtra("android.speech.extras.SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS", 3000L);
        i.putExtra("android.speech.extras.SPEECH_INPUT_MINIMUM_LENGTH_MILLIS", 6000L);
        return i;
    }

    /** Cria o reconhecedor cedo, para a primeira fala não pagar o custo. */
    void prepararFala() {
        try {
            if (fala == null && android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
                fala = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
                fala.setRecognitionListener(new Ouvinte());
            }
        } catch (Exception ignorado) { }
    }

    void iniciarFala() { iniciarFala(false); }

    void iniciarFala(boolean celular) {
        ui.post(() -> {
            if (celular && !envioPronto()) return;
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2);
                status("aviso", "Permita o microfone e segure de novo.");
                return;
            }
            if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
                status("erro", "Ditado do Android indisponível neste aparelho.");
                return;
            }
            if (fala == null) {
                fala = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
                fala.setRecognitionListener(new Ouvinte());
            }
            acumulado = "";
            ultimoParcial = "";
            ultimaFinalMs = System.currentTimeMillis();
            jaEnviado = false;
            paraCelular = celular;
            sessaoFala++;
            falaCancelada = false;
            segurando = true;
            ouvindo = true;
            status("aviso", "Ouvindo… solte para enviar.");
            try {
                fala.startListening(intencaoEscuta());
            } catch (Exception e) {
                segurando = false;
                ouvindo = false;
                status("erro", "Não consegui ouvir: " + e.getMessage());
            }
        });
    }

    /** O reconhecedor encerra sozinho nas pausas; enquanto o dedo está preso,
        ele apenas acumula e volta a ouvir — nada é enviado. */
    void continuarOuvindo() {
        ui.postDelayed(() -> {
            if (!segurando || falaCancelada || fala == null) return;
            try {
                fala.startListening(intencaoEscuta());
            } catch (Exception ignorado) {
                segurando = false;
            }
        }, 120);
    }

    void pararFala(boolean confirmar) {
        segurando = false;
        ouvindo = false;
        try {
            web.post(() -> {
                if (web != null) web.evaluateJavascript(
                        "window.sefOuvindo && window.sefOuvindo(false)", null);
            });
        } catch (Exception ignorado) { }
        if (!confirmar) {
            falaCancelada = true;
            jaEnviado = true;
        }
        ui.post(() -> {
            if (fala == null) return;
            status("aviso", confirmar ? "Enviando o que foi falado…" : "Cancelando…");
            try { fala.stopListening(); } catch (Exception ignorado) { }
            if (confirmar && paraCelular) {
                // espera a última frase; enviar já cortaria o fim do ditado
                final int sessao = sessaoFala;
                ui.postDelayed(() -> {
                    if (sessao == sessaoFala) fecharDitadoCelular();
                }, 1800);
            } else if (confirmar) {
                enviarAcumulado();
                // se o resultado final não vier, usa o último texto parcial
                ui.postDelayed(() -> {
                    if (!jaEnviado && acumulado.trim().isEmpty() && !ultimoParcial.trim().isEmpty()) {
                        acumulado = ultimoParcial;
                        enviarAcumulado();
                    }
                }, 900);
            }
        });
    }

    /** Envia só ao soltar; o Enter vai depois de todo o texto. */
    void enviarAcumulado() {
        if (jaEnviado) return;
        String texto = acumulado.trim();
        if (texto.isEmpty()) return;
        jaEnviado = true;
        mostrarFala(texto);
        if (paraCelular) enviarNoCelular(texto);
        else enviarTexto(texto, true);
        acumulado = "";
        ultimoParcial = "";
    }

    /** Fecha o ditado com o que houver, incluindo a última frase parcial. */
    void fecharDitadoCelular() {
        if (jaEnviado) return;
        acumulado = (acumulado + " " + ultimoParcial).trim();
        ultimoParcial = "";
        if (acumulado.isEmpty()) {
            jaEnviado = true;
            status("aviso", "Não ouvi nada. Segure e fale de novo.");
            return;
        }
        enviarAcumulado();
    }

    // ------------------------------------------------------------ IAs no celular
    boolean envioPronto() {
        if (Provedores.ativas(this).isEmpty()) {
            status("erro", "Marque pelo menos uma IA.");
            web.post(() -> web.evaluateJavascript("window.sefProvedores && window.sefProvedores()", null));
            return false;
        }
        if (ServicoEnvio.instancia != null) return true;
        status("erro", "Falta ligar o serviço de envio (só na primeira vez).");
        web.post(() -> web.evaluateJavascript("window.sefConfCelular && window.sefConfCelular()", null));
        return false;
    }

    void enviarNoCelular(String texto) {
        ui.post(() -> {
            if (texto == null || texto.trim().isEmpty() || !envioPronto()) return;
            ServicoEnvio s = ServicoEnvio.instancia;
            if (s == null || !s.enviarParaTodos(texto.trim())) {
                status("aviso", "Ainda estou enviando a mensagem anterior.");
                return;
            }
            status("aviso", "Enviando às IAs marcadas…");
            web.evaluateJavascript(
                    "window.sefEnviado && window.sefEnviado(" + JSONObject.quote(texto) + ")", null);
        });
    }

    void abrirAjuste(String qual) {
        ui.post(() -> {
            Uri pacote = Uri.fromParts("package", getPackageName(), null);
            Intent detalhes = new Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote);
            Intent i = detalhes;
            if ("acessibilidade".equals(qual)) {
                i = new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS);
            } else if ("janelas".equals(qual)) {
                // tela "Outras permissões" do HyperOS/MIUI
                i = new Intent("miui.intent.action.APP_PERM_EDITOR");
                i.putExtra("extra_pkgname", getPackageName());
            }
            try {
                startActivity(i);
            } catch (Exception e) {
                try { startActivity(detalhes); } catch (Exception ignorado) { }
            }
        });
    }

    long ultimaFinalMs = 0;

    static String maiuscula(String t) {
        if (t == null || t.isEmpty()) return "";
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    void resultadoFala(Bundle dados, boolean fim) {
        java.util.ArrayList<String> lista = dados.getStringArrayList(
                android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
        String texto = (lista != null && !lista.isEmpty()) ? lista.get(0) : "";
        if (falaCancelada) {
            falaCancelada = false;
            return;
        }
        if (!fim) {
            ultimoParcial = texto;
            if (!texto.isEmpty()) {
                mostrarFala(acumulado.isEmpty() ? texto : acumulado + " " + texto);
            }
            return;
        }
        ultimoParcial = "";
        if (!texto.isEmpty()) {
            String limpo = texto.trim();
            long agora = System.currentTimeMillis();
            if (acumulado.isEmpty()) {
                acumulado = maiuscula(limpo);
            } else {
                // evita repetir o fim que o motor já tinha mandado
                String a = acumulado.trim();
                String b = limpo;
                for (int k = Math.min(a.length(), b.length()); k > 3; k--) {
                    if (a.regionMatches(true, a.length() - k, b, 0, k)) {
                        b = b.substring(k).trim();
                        break;
                    }
                }
                if (!b.isEmpty()) {
                    long pausa = agora - ultimaFinalMs;
                    String sep = pausa > 1500 ? ". " : ", ";
                    acumulado += sep + (sep.equals(". ") ? maiuscula(b) : b);
                }
            }
            ultimaFinalMs = agora;
            mostrarFala(acumulado);
        }
        if (segurando) {
            ui.postDelayed(this::continuarOuvindo, 200);
            return;
        }
        enviarAcumulado();
    }

    void mostrarFala(String texto) {
        final String t = texto;
        web.post(() -> {
            try {
                if (web != null) web.evaluateJavascript(
                        "window.sefFala && window.sefFala(" + JSONObject.quote(t) + ")", null);
            } catch (Exception ignorado) { }
        });
    }

    class Ouvinte implements android.speech.RecognitionListener {
        public void onReadyForSpeech(Bundle b) {
            status("aviso", "Ouvindo… solte para enviar.");
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Exception ignorado) { }
            try {
                web.post(() -> {
                    if (web != null) web.evaluateJavascript(
                            "window.sefOuvindo && window.sefOuvindo(true)", null);
                });
            } catch (Exception ignorado) { }
        }
        public void onBeginningOfSpeech() { }
        public void onRmsChanged(float f) { }
        public void onBufferReceived(byte[] b) { }
        public void onEndOfSpeech() { }
        public void onEvent(int tipo, Bundle b) { }
        public void onError(int codigo) {
            if (falaCancelada) {
                falaCancelada = false;
                status("aviso", "Cancelado.");
                return;
            }
            // 6 = silêncio, 7 = não entendeu, 8 = ocupado: segue ouvindo
            if (segurando && (codigo == 6 || codigo == 7 || codigo == 8)) {
                continuarOuvindo();
                return;
            }
            if (paraCelular && !segurando) {
                fecharDitadoCelular();
                return;
            }
            segurando = false;
            ouvindo = false;
            if (jaEnviado) return;
            status("erro", "Ditado: erro " + codigo + ". Segure de novo.");
        }
        public void onResults(Bundle b) { resultadoFala(b, true); }
        public void onPartialResults(Bundle b) { resultadoFala(b, false); }
    }

    // ------------------------------------------------------------ digitar
    void digitarTexto(String texto) {
        enviarTexto(texto, false);
    }

    /** Digita o texto e, se pedido, pressiona Enter no fim. */
    void enviarTexto(String texto, boolean comEnter) {
        if (texto == null || texto.isEmpty()) return;
        if (pc == null) {
            guardarNaFila(texto, comEnter);
            status("aviso", "Sem conexão: mensagem guardada na fila.");
            return;
        }
        String t = texto.replace("\r", "").replace("\t", " ");
        final String conteudo = t;
        fila.execute(() -> {
            segurarCpu(true);
            try {
                digitarAgora(conteudo);
                if (comEnter) {
                    pausa(120); // deixa a última tecla (e teclas mortas) assentarem
                    enviarRaw(0, 0x28); pausa(30);
                    enviarRaw(0, 0); pausa(30);
                }
                final String enviado = conteudo;
                web.post(() -> {
                    try {
                        if (web != null) web.evaluateJavascript(
                                "window.sefEnviado && window.sefEnviado(" + JSONObject.quote(enviado) + ")", null);
                    } catch (Exception ignorado) { }
                });
                status("ok", (comEnter ? "Enviado" : "Texto digitado")
                        + " (" + conteudo.length() + " caracteres)");
            } finally {
                segurarCpu(false);
            }
        });
    }

    /** Laço de digitação; roda na fila, nunca na thread da interface. */
    java.util.List<org.json.JSONObject> lerFila() {
        java.util.List<org.json.JSONObject> itens = new java.util.ArrayList<>();
        try {
            org.json.JSONArray a = new org.json.JSONArray(prefs.getString("fila", "[]"));
            for (int i = 0; i < a.length(); i++) itens.add(a.getJSONObject(i));
        } catch (Exception ignorado) { }
        return itens;
    }

    void salvarFila(java.util.List<org.json.JSONObject> itens) {
        org.json.JSONArray a = new org.json.JSONArray();
        for (org.json.JSONObject o : itens) a.put(o);
        prefs.edit().putString("fila", a.toString()).apply();
    }

    void guardarNaFila(String texto, boolean comEnter) {
        java.util.List<org.json.JSONObject> itens = lerFila();
        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("t", texto);
            o.put("enter", comEnter);
            o.put("ok", false);
            itens.add(o);
        } catch (Exception ignorado) { }
        salvarFila(itens);
    }

    /** Abre o Telegram no chat do bot (sem navegador). */
    void abrirTelegram(String usuario) {
        // https primeiro: o Telegram intercepta o link e abre a conversa certa
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/" + usuario));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=" + usuario));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception ignorado) {
                status("erro", "Telegram não encontrado neste celular.");
            }
        }
    }

    /** Controla a janela ativa do PC: max, min ou fechar. */
    void controlarJanela(String acao) {
        boolean win = "windows".equals(prefs.getString("so", "linux"));
        int mods;
        int uso;
        if ("max".equals(acao)) {
            mods = 0x08;
            uso = win ? 0x52 : 0x4B; // Win+Up / Meta+PageUp
        } else if ("min".equals(acao)) {
            mods = 0x08;
            uso = win ? 0x51 : 0x4E; // Win+Down / Meta+PageDown
        } else if ("restaurar".equals(acao)) {
            mods = 0x08;
            uso = 0x07; // Meta+D / Win+D: área de trabalho (restaura no 2º toque)
        } else {
            mods = 0x04;
            uso = 0x3D; // Alt+F4 nos dois
        }
        fila.execute(() -> {
            try {
                enviarRaw(mods, uso); pausa(70);
                enviarRaw(mods, 0); pausa(50);
                enviarRaw(0, 0);
                soltarGarantido();
            } catch (Exception ignorado) { }
        });
    }

    /** Abre o Konsole e roda um comando (ex.: "hermes webapp"). */
    void rodarNoTerminal(String comando) {
        if (pc == null) { status("erro", "Sem conexão com o PC."); return; }
        fila.execute(() -> {
            segurarCpu(true);
            try {
                enviarRaw(0x08, 0); pausa(120); enviarRaw(0, 0); pausa(600);
                digitarAgora("konsole"); pausa(400);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                pausa(2500); // terminal abrir
                digitarAgora(comando); pausa(200);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                soltarGarantido();
            } finally {
                segurarCpu(false);
            }
        });
    }

    /** Assina o Hermes: roda no Konsole, fecha o terminal e força o Chrome na frente. */
    void assinarHermesJava(String url) {
        if (pc == null) { status("erro", "Sem conexão com o PC."); return; }
        fila.execute(() -> {
            segurarCpu(true);
            try {
                enviarRaw(0x08, 0); pausa(120); enviarRaw(0, 0); pausa(600);
                digitarAgora("konsole"); pausa(400);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                pausa(2600);
                digitarAgora("hermes webapp"); pausa(200);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                pausa(3500);
                // fecha o Konsole
                enviarRaw(0x04, 0x3D); pausa(80); enviarRaw(0x04, 0); pausa(60); enviarRaw(0, 0);
                pausa(700);
                // Chrome na frente, já na URL do Hermes
                enviarRaw(0x08, 0); pausa(120); enviarRaw(0, 0); pausa(600);
                digitarAgora("chrome"); pausa(400);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                pausa(1500);
                enviarRaw(0x01, 0x0F); pausa(60); enviarRaw(0x01, 0); pausa(40); enviarRaw(0, 0);
                pausa(250);
                digitarAgora(url); pausa(250);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                soltarGarantido();
            } finally {
                segurarCpu(false);
            }
        });
    }

    /** Abre uma URL no Chrome: Super, "chrome", Enter, Ctrl+L, digita, Enter. */
    void abrirUrlNoPc(String url) { abrirUrlNoPc(url, 0); }

    void abrirUrlNoPc(String url, boolean novoChat) { abrirUrlNoPc(url, novoChat ? 1 : 0); }

    /** modo 0 = só abrir, 1 = novo chat (Ctrl+Shift+O), 2 = nova sessão do DSH (Ctrl+Shift+,). */
    void abrirUrlNoPc(String url, int modo) {
        if (pc == null) { status("erro", "Sem conexão com o PC."); return; }
        fila.execute(() -> {
            segurarCpu(true);
            try {
                enviarRaw(0x08, 0); pausa(120); enviarRaw(0, 0); pausa(600);
                digitarAgora("chrome"); pausa(400);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                pausa(1500);
                enviarRaw(0x01, 0x0F); pausa(60); enviarRaw(0x01, 0); pausa(40); enviarRaw(0, 0);
                pausa(250);
                digitarAgora(url); pausa(250);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                soltarGarantido();
                if (modo > 0) {
                    pausa(1800); // deixa a página carregar
                    int tecla = modo == 2 ? 0x36 : 0x12; // vírgula (DSH) / O (ChatGPT)
                    enviarRaw(0x03, tecla); pausa(60);
                    enviarRaw(0x03, 0); pausa(40); enviarRaw(0, 0);
                }
            } finally {
                segurarCpu(false);
            }
        });
    }

    /** Abre o app no PC pelo launcher: Super, digita o nome, Enter. */
    void abrirNoPc(String nome) {
        if (pc == null) { status("erro", "Sem conexão com o PC."); return; }
        fila.execute(() -> {
            segurarCpu(true);
            try {
                enviarRaw(0x08, 0); pausa(120); enviarRaw(0, 0); pausa(500);
                digitarAgora(nome); pausa(400);
                enviarRaw(0, 0x28); pausa(80); enviarRaw(0, 0);
                pausa(300);
                soltarGarantido();
            } finally {
                segurarCpu(false);
            }
        });
    }

    /** Se a digitação engasgar, solta as teclas antes do PC começar a repetir. */
    void iniciarVigiaTeclas() {
        Thread vigia = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    return;
                }
                if (digitando && System.currentTimeMillis() - ultimoReporte > 250) {
                    try { enviarRaw(0, 0); } catch (Exception ignorado) { }
                }
            }
        }, "vigia-teclas");
        vigia.setDaemon(true);
        vigia.start();
    }

    /** Solta todas as teclas e confirma: em celular lento o release se perde. */
    boolean soltarGarantido() {
        for (int i = 0; i < 4; i++) {
            if (enviarRaw(0, 0)) {
                pausa(5);
                return true;
            }
            pausa(45);
        }
        return false;
    }

    void digitarAgora(String conteudo) {
        digitando = true;
        try {
        for (int i = 0; i < conteudo.length(); i++) {
            char c = conteudo.charAt(i);
            if (c == '\n') {
                enviarRaw(0, 0x28); pausa(30);
                soltarGarantido(); pausa(30);
                continue;
            }
            int[][] seq = TEXTO.get(String.valueOf(c));
            if (seq == null) continue;
            for (int[] passo : seq) {
                enviarRaw(passo[0], passo[1]);
                pausa(Math.max(12, velocidadeDigitar / 2)); // segura o suficiente
                soltarGarantido();
                pausa(velocidadeDigitar);
            }
        }
        soltarGarantido(); // fecha o texto sem tecla presa
        // rajada final: sobrevive a perda de pacote em link instável
        for (int i = 0; i < 8; i++) {
            try { enviarRaw(0, 0); } catch (Exception ignorado) { }
            pausa(60);
        }
        } finally {
            digitando = false;
        }
    }

    class Ponte {
        /** tipo: "tocar", "apertar" (segurar) ou "soltar". */
        @JavascriptInterface
        public boolean acao(String combo, String tipo) {
            if (pc == null) return false;
            fila.execute(() -> {
                if ("tocar".equals(tipo)) {
                    apertar(combo);
                    pausa(40);
                    soltar(combo);
                } else if ("apertar".equals(tipo)) {
                    apertar(combo);
                } else if ("soltar".equals(tipo)) {
                    soltar(combo);
                }
            });
            return true;
        }

        /** Digita no PC o texto digitado/ditado no celular (layout ABNT2). */
        @JavascriptInterface
        public void digitar(String texto) {
            digitarTexto(texto);
        }

        /** Envia o texto e pressiona Enter no PC. */
        @JavascriptInterface
        public void enviar(String texto) {
            enviarTexto(texto, true);
        }

        /** Começa a ouvir; o texto reconhecido é enviado ao soltar. */
        /** Reconecta ao último PC sem passar pelas configurações. */
        @JavascriptInterface
        public void setLayout(String nome) {
            trocarLayout(nome);
        }

        @JavascriptInterface
        public void setVelocidade(int ms) {
            velocidadeDigitar = Math.max(1, Math.min(80, ms));
            prefs.edit().putInt("velocidade", velocidadeDigitar).apply();
            status("ok", "Velocidade da digitação: " + velocidadeDigitar + " ms");
        }

        @JavascriptInterface
        public String filaJson() {
            try {
                org.json.JSONArray a = new org.json.JSONArray();
                java.util.List<org.json.JSONObject> itens = lerFila();
                for (int i = 0; i < itens.size(); i++) {
                    org.json.JSONObject o = new org.json.JSONObject(itens.get(i).toString());
                    o.put("i", i);
                    a.put(o);
                }
                return a.toString();
            } catch (Exception e) {
                return "[]";
            }
        }

        @JavascriptInterface
        public void enviarFila(int indice) {
            java.util.List<org.json.JSONObject> itens = lerFila();
            if (indice < 0 || indice >= itens.size()) return;
            try {
                org.json.JSONObject o = itens.get(indice);
                if (pc == null) { status("erro", "Ainda sem conexão com o PC."); return; }
                enviarTexto(o.optString("t"), o.optBoolean("enter", true));
                o.put("ok", true);
                itens.set(indice, o);
                salvarFila(itens);
            } catch (Exception ignorado) { }
        }

        @JavascriptInterface
        public void limparFila() {
            prefs.edit().putString("fila", "[]").apply();
        }

        @JavascriptInterface
        public void abrirApp(String nome) {
            abrirNoPc(nome);
        }

        @JavascriptInterface
        public void abrirUrl(String url) {
            abrirUrlNoPc(url);
        }

        @JavascriptInterface
        public void abrirUrlNovoChat(String url) {
            abrirUrlNoPc(url, true);
        }

        @JavascriptInterface
        public void abrirTelegram(String usuario) {
            MainActivity.this.abrirTelegram(usuario);
        }

        @JavascriptInterface
        public void janela(String acao) {
            controlarJanela(acao);
        }

        @JavascriptInterface
        public void setSo(String sistema) {
            prefs.edit().putString("so", "windows".equals(sistema) ? "windows" : "linux").apply();
            status("ok", "Sistema do PC: " + ("windows".equals(sistema) ? "Windows" : "Linux"));
        }

        @JavascriptInterface
        public void rodarTerminal(String comando) {
            rodarNoTerminal(comando);
        }

        @JavascriptInterface
        public void assinarHermes(String url) {
            assinarHermesJava(url);
        }

        @JavascriptInterface
        public void abrirUrlNovoDsH(String url) {
            abrirUrlNoPc(url, 2);
        }

        @JavascriptInterface
        public void reconectar() {
            tentativasReconexao = 0;
            String end = prefs.getString("pc", "");
            if (end.isEmpty()) {
                status("aviso", "Nenhum PC salvo. Use ⚙ para parear.");
                return;
            }
            conectar(end);
        }

        @JavascriptInterface
        public void mouseMover(int dx, int dy) {
            enviarMouse(0, dx, dy, 0);
        }

        @JavascriptInterface
        public void mouseClique(int botao, boolean apertado) {
            enviarMouse(apertado ? (1 << Math.max(0, botao - 1)) : 0, 0, 0, 0);
        }

        @JavascriptInterface
        public void mouseRoda(int delta) {
            enviarMouse(0, 0, 0, delta);
        }

        @JavascriptInterface
        public void falarIniciar() {
            iniciarFala();
        }

        /** Modo toque: começa a ouvir; no segundo toque, para e envia. */
        @JavascriptInterface
        public void falarAlternar() {
            if (segurando) {
                pararFala(true);
            } else {
                iniciarFala();
            }
        }

        /** Dita para as IAs do próprio celular (se já estiver ouvindo, envia). */
        @JavascriptInterface
        public void falarIniciarCelular() {
            alternarDitadoCelular();
        }

        @JavascriptInterface
        public String provedores() {
            return Provedores.json(MainActivity.this);
        }

        @JavascriptInterface
        public String outrosApps() {
            return Provedores.outrosJson(MainActivity.this);
        }

        @JavascriptInterface
        public void marcarProvedor(String id, boolean ligar) {
            Provedores.marcar(MainActivity.this, id, ligar);
        }

        @JavascriptInterface
        public void adicionarProvedor(String pacote) {
            Provedores.adicionar(MainActivity.this, pacote);
        }

        @JavascriptInterface
        public void removerProvedor(String pacote) {
            Provedores.remover(MainActivity.this, pacote);
        }

        @JavascriptInterface
        public void enviarCelular(String texto) {
            enviarNoCelular(texto);
        }

        @JavascriptInterface
        public boolean envioLigado() {
            return ServicoEnvio.instancia != null;
        }

        @JavascriptInterface
        public void ajuste(String qual) {
            abrirAjuste(qual);
        }

        /** Copia o resultado do último envio e os nomes dos botões vistos. */
        @JavascriptInterface
        public void copiarDiagnostico() {
            SharedPreferences p = getSharedPreferences("envio", MODE_PRIVATE);
            StringBuilder s = new StringBuilder(p.getString("resumo", "Nenhum envio ainda."));
            for (Provedores.Ia d : Provedores.ativas(MainActivity.this)) {
                s.append("\n\n").append(d.nome).append(": ")
                        .append(p.getString("res_" + d.id, "sem envio")).append("\n")
                        .append(p.getString("diag_" + d.id, ""));
            }
            ui.post(() -> {
                android.content.ClipboardManager c =
                        (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                c.setPrimaryClip(android.content.ClipData.newPlainText("diagnóstico", s));
                status("aviso", "Diagnóstico copiado.");
            });
        }

        @JavascriptInterface
        public void falarConfirmar() {
            pararFala(true);
        }

        @JavascriptInterface
        public void falarCancelar() {
            pararFala(false);
        }

        @JavascriptInterface
        public String pareados() {
            JSONArray a = new JSONArray();
            try {
                if (adaptador != null) {
                    String ultimo = prefs.getString("pc", "");
                    java.util.List<BluetoothDevice> ds =
                            new java.util.ArrayList<>(adaptador.getBondedDevices());
                    ds.sort((x, y) -> nome(x).compareToIgnoreCase(nome(y)));
                    for (int i = 0; i < ds.size(); i++) {
                        if (ds.get(i).getAddress().equals(ultimo)) {
                            BluetoothDevice d = ds.remove(i);
                            ds.add(0, d);
                            break;
                        }
                    }
                    for (BluetoothDevice d : ds) {
                        JSONObject o = new JSONObject();
                        o.put("nome", nome(d));
                        o.put("end", d.getAddress());
                        o.put("atual", pc != null && pc.equals(d));
                        o.put("ultimo", d.getAddress().equals(ultimo));
                        a.put(o);
                    }
                }
            } catch (Exception ignorado) { }
            return a.toString();
        }

        @JavascriptInterface
        public void conectar(String end) {
            if (hid == null || adaptador == null) return;
            prefs.edit().putString("pc", end).apply();
            try {
                BluetoothDevice d = adaptador.getRemoteDevice(end);
                if (pc != null && !pc.equals(d)) hid.disconnect(pc);
                status("aviso", "Conectando a " + nome(d) + "…");
                hid.connect(d);
            } catch (Exception e) {
                status("erro", "Não consegui conectar. Pareie de novo pelo PC.");
            }
        }

        @JavascriptInterface
        public void ficarVisivel() {
            ui.post(() -> {
                try {
                    Intent i = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
                    i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180);
                    startActivity(i);
                } catch (Exception ignorado) { }
            });
        }

        @JavascriptInterface
        public void vibrar(int ms) {
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(Math.max(1, ms), VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Exception ignorado) { }
        }
    }
}
