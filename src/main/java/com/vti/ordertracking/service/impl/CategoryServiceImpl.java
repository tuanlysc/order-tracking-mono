package com.vti.ordertracking.service.impl;

import com.vti.ordertracking.dto.request.CategoryRequest;
import com.vti.ordertracking.dto.response.CategoryResponse;
import com.vti.ordertracking.entity.Category;
import com.vti.ordertracking.exception.BusinessException;
import com.vti.ordertracking.exception.ErrorCode;
import com.vti.ordertracking.repository.CategoryNode;
import com.vti.ordertracking.repository.CategoryRepository;
import com.vti.ordertracking.service.CategoryService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CategoryServiceImpl implements CategoryService {

    public static final int MAX_DEPTH = 3;
    CategoryRepository categoryRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getTree() {
        Tree tree = loadTree();
        return tree.childrenOf(null).stream().map(tree::toResponse).toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        String parentId = blankToNull(request.parentId());
        Tree tree = loadTree();

        if (parentId != null) {
            requireParentExists(tree, parentId);
            if (tree.depthOf(parentId) + 1 > MAX_DEPTH) {
                throw tooDeep();
            }
        }
        assertNameFree(name, parentId, "");

        Category category = categoryRepository.save(Category.builder()
                .name(name)
                .parent(parentId == null ? null : categoryRepository.getReferenceById(parentId))
                .build());
        return subtree(category.getId());
    }

    @Override
    @Transactional
    public CategoryResponse update(String id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_FOUND));
        String name = request.name().trim();
        String parentId = blankToNull(request.parentId());
        Tree tree = loadTree();

        if (parentId != null) {
            requireParentExists(tree, parentId);
            // Chọn chính nó hoặc con cháu của nó làm cha sẽ tạo vòng lặp, cây không còn gốc
            if (parentId.equals(id) || tree.isDescendant(parentId, id)) {
                throw new BusinessException(ErrorCode.CATEGORY_INVALID_PARENT,
                        "Không thể chọn chính danh mục này hoặc danh mục con của nó làm danh mục cha");
            }
            // Chuyển cả nhánh xuống dưới parent: độ sâu mới = độ sâu parent + chiều cao của nhánh
            if (tree.depthOf(parentId) + tree.heightOf(id) > MAX_DEPTH) {
                throw tooDeep();
            }
        }
        assertNameFree(name, parentId, id);

        category.setName(name);
        category.setParent(parentId == null ? null : categoryRepository.getReferenceById(parentId));
        return subtree(id);
    }

    private void assertNameFree(String name, String parentId, String excludeId) {
        long same = parentId == null
                ? categoryRepository.countRootByName(name, excludeId)
                : categoryRepository.countChildByName(parentId, name, excludeId);
        if (same > 0) {
            throw new BusinessException(ErrorCode.CATEGORY_NAME_EXISTED);
        }
    }

    private static void requireParentExists(Tree tree, String parentId) {
        if (!tree.contains(parentId)) {
            throw new BusinessException(ErrorCode.CATEGORY_INVALID_PARENT, "Danh mục cha không tồn tại");
        }
    }

    private static BusinessException tooDeep() {
        return new BusinessException(ErrorCode.CATEGORY_INVALID_PARENT,
                "Cây danh mục tối đa " + MAX_DEPTH + " cấp");
    }

    private CategoryResponse subtree(String id) {
        Tree tree = loadTree();
        return tree.toResponse(tree.get(id));
    }

    private Tree loadTree() {
        return new Tree(categoryRepository.findAllNodes());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static final class Tree {
        private final Map<String, CategoryNode> byId = new HashMap<>();
        private final Map<String, List<CategoryNode>> children = new HashMap<>();

        Tree(List<CategoryNode> nodes) {
            for (CategoryNode node : nodes) {
                byId.put(node.id(), node);
                children.computeIfAbsent(node.parentId(), key -> new ArrayList<>()).add(node);
            }
        }

        boolean contains(String id) {
            return byId.containsKey(id);
        }

        CategoryNode get(String id) {
            return byId.get(id);
        }

        List<CategoryNode> childrenOf(String parentId) {
            return children.getOrDefault(parentId, List.of());
        }

        int depthOf(String id) {
            int depth = 0;
            String current = id;
            while (current != null && depth <= 100) {
                depth++;
                CategoryNode node = byId.get(current);
                current = node == null ? null : node.parentId();
            }
            return depth;
        }

        int heightOf(String id) {
            int max = 0;
            for (CategoryNode child : childrenOf(id)) {
                max = Math.max(max, heightOf(child.id()));
            }
            return max + 1;
        }

        boolean isDescendant(String candidate, String ancestorId) {
            String current = candidate;
            int guard = 0;
            while (current != null && guard++ <= 100) {
                CategoryNode node = byId.get(current);
                if (node == null) {
                    return false;
                }
                current = node.parentId();
                if (ancestorId.equals(current)) {
                    return true;
                }
            }
            return false;
        }

        CategoryResponse toResponse(CategoryNode node) {
            List<CategoryResponse> kids = childrenOf(node.id()).stream().map(this::toResponse).toList();
            return new CategoryResponse(node.id(), node.name(), node.parentId(), kids);
        }
    }

}
