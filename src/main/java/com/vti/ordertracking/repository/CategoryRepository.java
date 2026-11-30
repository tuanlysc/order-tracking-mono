package com.vti.ordertracking.repository;

import com.vti.ordertracking.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, String> {

    @Query("select new com.vti.ordertracking.repository.CategoryNode(c.id, c.name, c.parent.id) "
            + "from Category c order by c.name asc, c.id asc")
    List<CategoryNode> findAllNodes();

    @Query("select count(c) from Category c where c.parent is null "
            + "and lower(c.name) = lower(:name) and c.id <> :excludeId")
    long countRootByName(@Param("name") String name, @Param("excludeId") String excludeId);

    @Query("select count(c) from Category c where c.parent.id = :parentId "
            + "and lower(c.name) = lower(:name) and c.id <> :excludeId")
    long countChildByName(@Param("parentId") String parentId, @Param("name") String name,
                          @Param("excludeId") String excludeId);
}
