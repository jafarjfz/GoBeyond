package gobeyond;

import java.lang.annotation.*;

/** Marks operations whose outcome is logged without passenger details. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Audited { }
