package dao;

import java.sql.SQLException;
import java.util.List;

/** ABSTRACTION: common CRUD contract implemented by each DAO. */
public interface CrudDAO<T> {
    void create(T item) throws SQLException;
    List<T> readAll() throws SQLException;
    void update(T item) throws SQLException;
    void delete(int id) throws SQLException;
}
