package com.fischer.heimdall.hibernate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SqlNormalizerTest {

    @Test
    void literalsInListsAndWhitespaceFold() {
        assertEquals("select b1_0.id from Book b1_0 where b1_0.title=? and b1_0.price>? and b1_0.id in (?, …)",
                SqlNormalizer.normalize("select b1_0.id\n  from Book b1_0 where b1_0.title='It''s' and b1_0.price>12.5 and b1_0.id in (?,?, ?)"));
        assertEquals("select ?", SqlNormalizer.normalize("select 1"));
        assertEquals("update t set a=? where id=?", SqlNormalizer.normalize("update t set a=-3 where id=?"));
        assertEquals("", SqlNormalizer.normalize(null));
        assertEquals("select", SqlNormalizer.verb("SELECT x from y").substring(0, 6));
    }
}
