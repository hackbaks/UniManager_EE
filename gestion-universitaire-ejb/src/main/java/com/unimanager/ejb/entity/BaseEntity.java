package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@MappedSuperclass
@Getter
@Setter
public abstract class BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BaseEntity)) return false;
        BaseEntity other = (BaseEntity) o;
        return id != null && id.equals(other.id) && other.canEqual(this);
    }

    /** Compare les types réels (les proxys Hibernate sont des sous-classes). */
    protected boolean canEqual(BaseEntity other) {
        return other.getClass().isAssignableFrom(getClass()) || getClass().isAssignableFrom(other.getClass());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
