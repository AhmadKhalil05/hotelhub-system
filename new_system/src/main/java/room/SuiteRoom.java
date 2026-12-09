package room;

import domain.RoomStatus;

import java.math.BigDecimal;

public class SuiteRoom extends Room {

    private static final BigDecimal ROOM_RATE =
            new BigDecimal("150");

    private static final BigDecimal BUTLER_RATE =
            new BigDecimal("30");

    private static final BigDecimal WELCOME_BASKET =
            new BigDecimal("25");

    public SuiteRoom(int number, RoomStatus status) {
        super(number, status);
    }

    @Override
    public BigDecimal charge(long nights) {
        BigDecimal nightlyTotal = ROOM_RATE.add(BUTLER_RATE);

        BigDecimal stayTotal =
                nightlyTotal.multiply(BigDecimal.valueOf(nights));

        return stayTotal.add(WELCOME_BASKET);
    }
}