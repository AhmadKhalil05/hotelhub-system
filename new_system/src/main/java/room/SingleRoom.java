package room;

import domain.RoomStatus;

import java.math.BigDecimal;

public class SingleRoom extends Room {

    private static final BigDecimal NIGHTLY_RATE =
            new BigDecimal("50");

    public SingleRoom(int number, RoomStatus status) {
        super(number, status);
    }

    @Override
    public BigDecimal charge(long nights) {
        return NIGHTLY_RATE.multiply(BigDecimal.valueOf(nights));
    }
}