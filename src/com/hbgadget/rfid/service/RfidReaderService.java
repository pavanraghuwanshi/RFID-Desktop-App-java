package com.hbgadget.rfid.service;

import com.hbgadget.rfid.util.HexUtils;
import com.solid.Gen2;
import com.solid.Gpio_Info;
import com.solid.ReaderInfo;
import com.solid.ReaderIp;
import com.solid.ReaderListener;
import com.solid.SReader;
import com.solid.TagData;

import java.util.List;

public class RfidReaderService {
    private SReader reader;

    public interface TagHandler {
        void onTag(TagData tag);

        void onError(Exception error);

        default void onGpio(Gpio_Info gpio) {
        }
    }

    public String normalizeAddress(String address) {
        String value = address == null ? "" : address.trim();
        if (value.isEmpty() || value.equals("tcp://")) {
            return "";
        }
        if (value.startsWith("tcp://") || value.startsWith("sld://")) {
            return value;
        }
        if (value.toUpperCase().startsWith("COM")) {
            return "sld:///" + value;
        }
        return "tcp://" + value;
    }

    public void connect(String address) throws Exception {
        disconnect();
        reader = SReader.create(normalizeAddress(address));
        reader.Connect();
    }

    public void disconnect() {
        if (reader != null) {
            reader.ShutDown();
            reader = null;
        }
    }

    public boolean isConnected() {
        return reader != null;
    }

    public void inventoryBurst(TagHandler handler, int cycles) throws Exception {
        ensureConnected();
        ReaderListener listener = listener(handler);
        reader.addReadListener(listener);
        try {
            Gen2.InventryValue value = new Gen2.InventryValue(4, 0);
            for (int i = 0; i < cycles; i++) {
                reader.Inventry(value, null);
            }
        } finally {
            reader.removeReadListener(listener);
        }
    }

    public void readMemory(String epc, Gen2.Bank bank, int address, int words, TagHandler handler) throws Exception {
        ensureConnected();
        ReaderListener listener = listener(handler);
        byte[] epcBytes = HexUtils.toBytes(epc);
        Gen2.Select select = new Gen2.Select(Gen2.Bank.EPC, 32, epcBytes.length * 8, epcBytes);
        Gen2.EmbedTagOp embed = new Gen2.EmbedTagOp(4, 0, bank, address, words, 0);
        reader.addReadListener(listener);
        try {
            for (int i = 0; i < 5; i++) {
                reader.Inventry_mix(embed, select);
            }
        } finally {
            reader.removeReadListener(listener);
        }
    }

    public byte[] readSingleTag(String epc, Gen2.Bank bank, int address, int words) throws Exception {
        ensureConnected();
        byte[] epcBytes = HexUtils.toBytes(epc);
        Gen2.Select select = new Gen2.Select(Gen2.Bank.EPC, 32, epcBytes.length * 8, epcBytes);
        return reader.ReadSingleTag(epcBytes, new Gen2.ReadData(bank, address, words), select);
    }

    public void writeUser(String epc, int address, String dataHex, int password) throws Exception {
        writeMemory(epc, Gen2.Bank.USER, address, dataHex, password);
    }

    public void writeMemory(String epc, Gen2.Bank bank, int address, String dataHex, int password) throws Exception {
        ensureConnected();
        byte[] epcBytes = HexUtils.toBytes(epc);
        byte[] data = HexUtils.toBytes(dataHex);
        if (data.length == 0 || data.length % 2 != 0) {
            throw new IllegalArgumentException("Data must be complete RFID words: 4 hex characters per word");
        }
        reader.WriteMemory(epcBytes, new Gen2.WriteData(bank, address, data.length / 2, data, password), null);
    }

    public void writeEpc(String dataHex, int password) throws Exception {
        ensureConnected();
        byte[] data = HexUtils.toBytes(dataHex);
        if (data.length == 0 || data.length % 2 != 0) {
            throw new IllegalArgumentException("EPC data must be complete RFID words");
        }
        reader.WriteEPC(new Gen2.WriteData(data.length / 2, data, password));
    }

    public void blockErase(String epc, Gen2.Bank bank, int address, int words, int password) throws Exception {
        ensureConnected();
        reader.BlockErase(new Gen2.BlockErase(bank, address, words, password), HexUtils.toBytes(epc), null);
    }

    public void lockTag(String epc, Gen2.LockBank bank, int action, int password) throws Exception {
        ensureConnected();
        reader.LockTag(bank, action, password, HexUtils.toBytes(epc), null);
    }

    public void killTag(String epc, int password) throws Exception {
        ensureConnected();
        reader.KillTag(HexUtils.toBytes(epc), password, null);
    }

    public TagData readSingleEpc() throws Exception {
        ensureConnected();
        return reader.ReadSingleEPC();
    }

    public void setPower(int power) throws Exception {
        ensureConnected();
        reader.setReaderPower(power);
    }

    public void setWritePower(int power, int antenna) throws Exception {
        ensureConnected();
        reader.setWritePower(power, antenna);
    }

    public void setPortReadPower(int p1, int p2, int p3, int p4) throws Exception {
        ensureConnected();
        reader.setPortReadPower(new int[] {p1, p2, p3, p4});
    }

    public int[] getPortReadPower() throws Exception {
        ensureConnected();
        return reader.getPortReadPower();
    }

    public void setAntennas(int[] antennas) throws Exception {
        ensureConnected();
        reader.setAntenna(antennas);
    }

    public List<Integer> detectAntennas() throws Exception {
        ensureConnected();
        return reader.AntennaDetected();
    }

    public int checkReturnLoss(int antenna) throws Exception {
        ensureConnected();
        return reader.CheckReturnLoss(antenna);
    }

    public void setRegion(SReader.Region region) throws Exception {
        ensureConnected();
        reader.setRegion(region);
    }

    public void setScanTime(int scanTime) throws Exception {
        ensureConnected();
        reader.setScanTime(scanTime);
    }

    public void setRetryTimes(int retryTimes) throws Exception {
        ensureConnected();
        reader.setRetryTimes(retryTimes);
    }

    public void setBuzzer(int buzzer) throws Exception {
        ensureConnected();
        reader.setBuzzer(buzzer);
    }

    public void setRate(int rate) throws Exception {
        ensureConnected();
        reader.setRate(rate);
    }

    public void setDrm(boolean enabled) throws Exception {
        ensureConnected();
        reader.setDRM(enabled);
    }

    public void setTagLength(int length) throws Exception {
        ensureConnected();
        reader.setTagLength(length);
    }

    public void setHeartBeatTime(int seconds) throws Exception {
        ensureConnected();
        reader.setHeartBeatTime(seconds);
    }

    public void setProfile(int profile) throws Exception {
        ensureConnected();
        reader.setProfile(profile);
    }

    public void setProfileGc(Gen2.Profile profile) throws Exception {
        ensureConnected();
        reader.setProfileGC(profile);
    }

    public void setProfileEx10(Gen2.ProfileEX10 profile) throws Exception {
        ensureConnected();
        reader.setProfileEX10(profile);
    }

    public void setReaderIp(String ip, String mask, String gateway) throws Exception {
        ensureConnected();
        reader.SetReaderIp(new ReaderIp(ip, mask, gateway));
    }

    public ReaderInfo getReaderInfo() throws Exception {
        ensureConnected();
        return reader.getReaderInfo();
    }

    public String getSerialNumber() throws Exception {
        ensureConnected();
        return reader.getSerialNO();
    }

    public String getDiagnostics() throws Exception {
        ensureConnected();
        StringBuilder text = new StringBuilder();
        ReaderInfo info = reader.getReaderInfo();
        text.append("Serial: ").append(reader.getSerialNO()).append('\n');
        text.append("Version: ").append(info.getVersionH()).append('.').append(info.getVersionL()).append('\n');
        text.append("Reader Type: ").append(info.Type()).append('\n');
        text.append("Power: ").append(info.getPower()).append('\n');
        text.append("Scan Time: ").append(info.getScanTime()).append('\n');
        text.append("Antennas: ").append(info.getAnt()).append('\n');
        text.append("Region: ").append(info.getCurrentRegionString()).append('\n');
        text.append("Cache Tag Length: ").append(reader.getCacheTagLength()).append('\n');
        text.append("Cache Tag Num: ").append(reader.getCacheTagNum()).append('\n');
        text.append("Read Mode: ").append(reader.getReadMode()).append('\n');
        text.append("Write Power: ").append(reader.getWritePower()).append('\n');
        text.append("Retry Times: ").append(reader.getRetryTimes()).append('\n');
        text.append("DRM: ").append(reader.getDRM()).append('\n');
        return text.toString();
    }

    public void setGpo(int id, int high, int seconds) throws Exception {
        ensureConnected();
        reader.setGPO(id, high, seconds);
    }

    public void startGpiMonitor(TagHandler handler) throws Exception {
        ensureConnected();
        reader.addReadListener(listener(handler));
        reader.Gpi_Listeners_start();
    }

    public void stopGpiMonitor() throws Exception {
        ensureConnected();
        reader.Gpi_Listeners_stop();
    }

    private ReaderListener listener(TagHandler handler) {
        return new ReaderListener() {
            @Override
            public void ReaderGPIO(Gpio_Info gpioInfo) {
                handler.onGpio(gpioInfo);
            }

            @Override
            public void ReaderException(Exception e) {
                handler.onError(e);
            }

            @Override
            public void TagReadData(TagData tagData) {
                handler.onTag(tagData);
            }
        };
    }

    private void ensureConnected() {
        if (reader == null) {
            throw new IllegalStateException("Reader not connected");
        }
    }
}
