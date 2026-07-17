package vn.eduone.examgeneration.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
public class InsufficientLeavesException extends RuntimeException {

    private final int available;
    private final int required;

    public InsufficientLeavesException(int available, int required) {
        super(String.format(
                "Không đủ lá để tạo đề. Cần %d lá, hiện có %d lá.",
                required, available));
        this.available = available;
        this.required = required;
    }

    public int getAvailable() { return available; }
    public int getRequired()  { return required; }
}
