package io.nekohasekai.sagernet.fmt.tsubasa;

import androidx.annotation.NonNull;

import com.esotericsoftware.kryo.io.ByteBufferInput;
import com.esotericsoftware.kryo.io.ByteBufferOutput;

import org.jetbrains.annotations.NotNull;

import io.nekohasekai.sagernet.fmt.AbstractBean;
import io.nekohasekai.sagernet.fmt.KryoConverters;

public class TsubasaBean extends AbstractBean {

    public String password;
    public String address;
    public String dns;
    public Integer mtu;
    public String transport;
    public String sni;
    public Boolean insecure;
    public Boolean obfs;
    public String obfsPrefix;
    public String look;
    public String lookName;
    public Integer paths;
    public Boolean fec;
    public Integer fecGen;
    public Integer fecMin;
    public String fecTarget;
    public String policy;
    public String window;
    public Integer keepalive;
    public String via;

    @Override
    public void initializeDefaultValues() {
        super.initializeDefaultValues();
        if (password == null) password = "";
        if (address == null) address = "10.9.0.2/24";
        if (dns == null) dns = "1.1.1.1";
        if (mtu == null) mtu = 1452;
        if (transport == null) transport = "udp";
        if (sni == null) sni = "";
        if (insecure == null) insecure = false;
        if (obfs == null) obfs = false;
        if (obfsPrefix == null) obfsPrefix = "none";
        if (look == null) look = "";
        if (lookName == null) lookName = "";
        if (paths == null) paths = 1;
        if (fec == null) fec = false;
        if (fecGen == null) fecGen = 16;
        if (fecMin == null) fecMin = 0;
        if (fecTarget == null) fecTarget = "0.001";
        if (policy == null) policy = "auto";
        if (window == null) window = "auto";
        if (keepalive == null) keepalive = 15;
        if (via == null) via = "";
    }

    @Override
    public void serialize(ByteBufferOutput output) {
        output.writeInt(2);
        super.serialize(output);
        output.writeString(password);
        output.writeString(address);
        output.writeString(dns);
        output.writeInt(mtu);
        output.writeString(transport);
        output.writeString(sni);
        output.writeBoolean(insecure);
        output.writeBoolean(obfs);
        output.writeString(obfsPrefix);
        output.writeString(look);
        output.writeString(lookName);
        output.writeInt(paths);
        output.writeBoolean(fec);
        output.writeInt(fecGen);
        output.writeInt(fecMin);
        output.writeString(fecTarget);
        output.writeString(policy);
        output.writeString(window);
        output.writeInt(keepalive);
        output.writeString(via);
    }

    @Override
    public void deserialize(ByteBufferInput input) {
        int version = input.readInt();
        super.deserialize(input);
        password = input.readString();
        address = input.readString();
        dns = input.readString();
        mtu = input.readInt();
        transport = input.readString();
        sni = input.readString();
        insecure = input.readBoolean();
        obfs = input.readBoolean();
        obfsPrefix = input.readString();
        look = input.readString();
        lookName = input.readString();
        paths = input.readInt();
        fec = input.readBoolean();
        fecGen = input.readInt();
        fecMin = input.readInt();
        fecTarget = input.readString();
        policy = input.readString();
        window = input.readString();
        keepalive = input.readInt();
        if (version >= 2) {
            via = input.readString();
        }
        if (via == null) via = "";
    }

    @Override
    public boolean canTCPing() {
        return false;
    }

    @Override
    public boolean canICMPing() {
        return false;
    }

    @NotNull
    @Override
    public TsubasaBean clone() {
        return KryoConverters.deserialize(new TsubasaBean(), KryoConverters.serialize(this));
    }

    public static final Creator<TsubasaBean> CREATOR = new CREATOR<TsubasaBean>() {
        @NonNull
        @Override
        public TsubasaBean newInstance() {
            return new TsubasaBean();
        }

        @Override
        public TsubasaBean[] newArray(int size) {
            return new TsubasaBean[size];
        }
    };
}
