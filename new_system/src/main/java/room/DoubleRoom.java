package room;

import domain.RoomStatus;

import java.math.BigDecimal;

public class DoubleRoom extends Room {

    private static final BigDecimal ROOM_RATE =
            new BigDecimal("80");

    private static final BigDecimal BREAKFAST_RATE =
            new BigDecimal("10");

    public DoubleRoom(int number, RoomStatus status) {
        super(number, status);
    }

    @Override
    public BigDecimal charge(long nights) {
        BigDecimal nightlyTotal = ROOM_RATE.add(BREAKFAST_RATE);

        return nightlyTotal.multiply(BigDecimal.valueOf(nights));
    }
}