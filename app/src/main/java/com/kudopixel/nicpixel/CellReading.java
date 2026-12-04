package com.kudopixel.nicpixel;

import android.os.Build;
import android.telephony.*;

final class CellReading {
    final String technology, identity, details;
    final int dbm;
    final boolean registered;
    final long timestamp;

    CellReading(CellInfo cell) {
        registered = cell.isRegistered();
        timestamp = cell.getTimeStamp() / 1000000L;
        String tech = "Unknown", id = "Unavailable", extra = "";
        int strength = Integer.MAX_VALUE;
        if (cell instanceof CellInfoLte) {
            CellInfoLte c = (CellInfoLte) cell;
            CellIdentityLte i = c.getCellIdentity();
            CellSignalStrengthLte s = c.getCellSignalStrength();
            tech = "LTE"; strength = s.getDbm();
            id = "MCC " + value(i.getMcc()) + " / MNC " + value(i.getMnc()) + " / CI " + value(i.getCi());
            extra = "PCI " + value(i.getPci()) + " · TAC " + value(i.getTac());
            if (Build.VERSION.SDK_INT >= 24) extra += " · EARFCN " + value(i.getEarfcn());
            if (Build.VERSION.SDK_INT >= 26) extra += "\nRSRP " + value(s.getRsrp()) + " dBm · RSRQ " + value(s.getRsrq()) + " dB · RSSNR " + value(s.getRssnr()) + " dB";
        } else if (cell instanceof CellInfoGsm) {
            CellInfoGsm c = (CellInfoGsm) cell;
            CellIdentityGsm i = c.getCellIdentity();
            tech = "GSM"; strength = c.getCellSignalStrength().getDbm();
            id = "MCC " + value(i.getMcc()) + " / MNC " + value(i.getMnc()) + " / CID " + value(i.getCid());
            extra = "LAC " + value(i.getLac());
            if (Build.VERSION.SDK_INT >= 24) extra += " · ARFCN " + value(i.getArfcn()) + " · BSIC " + value(i.getBsic());
        } else if (cell instanceof CellInfoWcdma) {
            CellInfoWcdma c = (CellInfoWcdma) cell;
            CellIdentityWcdma i = c.getCellIdentity();
            tech = "WCDMA"; strength = c.getCellSignalStrength().getDbm();
            id = "MCC " + value(i.getMcc()) + " / MNC " + value(i.getMnc()) + " / CID " + value(i.getCid());
            extra = "LAC " + value(i.getLac()) + " · PSC " + value(i.getPsc());
            if (Build.VERSION.SDK_INT >= 24) extra += " · UARFCN " + value(i.getUarfcn());
        } else if (Build.VERSION.SDK_INT >= 29 && cell instanceof CellInfoNr) {
            CellInfoNr c = (CellInfoNr) cell;
            CellIdentityNr i = (CellIdentityNr) c.getCellIdentity();
            CellSignalStrengthNr s = (CellSignalStrengthNr) c.getCellSignalStrength();
            tech = "NR"; strength = s.getDbm();
            id = "MCC " + i.getMccString() + " / MNC " + i.getMncString() + " / NCI " + value(i.getNci());
            extra = "PCI " + value(i.getPci()) + " · TAC " + value(i.getTac()) + " · NRARFCN " + value(i.getNrarfcn()) + "\nSS-RSRP " + value(s.getSsRsrp()) + " · SS-RSRQ " + value(s.getSsRsrq()) + " · SS-SINR " + value(s.getSsSinr());
        } else if (cell instanceof CellInfoCdma) {
            CellInfoCdma c = (CellInfoCdma) cell;
            tech = "CDMA"; strength = c.getCellSignalStrength().getDbm();
            id = "Base station " + value(c.getCellIdentity().getBasestationId());
        } else if (Build.VERSION.SDK_INT >= 29 && cell instanceof CellInfoTdscdma) {
            CellInfoTdscdma c = (CellInfoTdscdma) cell;
            tech = "TD-SCDMA"; strength = c.getCellSignalStrength().getDbm();
            id = "CID " + value(c.getCellIdentity().getCid());
        }
        technology = tech; identity = id; details = extra; dbm = strength;
    }

    static String value(long value) {
        return value == Integer.MAX_VALUE || value == Long.MAX_VALUE ? "—" : Long.toString(value);
    }
    boolean hasSignal() { return dbm != Integer.MAX_VALUE && dbm < 0 && dbm >= -160; }
}
