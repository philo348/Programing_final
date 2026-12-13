package hospital.storage;

import hospital.departments.*;
import java.io.IOException;
import java.util.*;

public final class DepartmentFile {
    private DepartmentFile() {}

    // Collect descendants even if the caller only supplies roots.
    static Map<UUID, DepartmentComponent> collect(Collection<? extends DepartmentComponent> roots)
            throws IOException {
        Map<UUID, DepartmentComponent> result = new LinkedHashMap<>();
        Queue<DepartmentComponent> queue = new ArrayDeque<>(roots);
        while (!queue.isEmpty()) {
            DepartmentComponent node = queue.remove();
            DepartmentComponent previous = result.putIfAbsent(node.getId(), node);
            if (previous == node) continue;
            if (previous != null) throw new IOException("Duplicate department ID " + node.getId());
            if (node instanceof Department branch) queue.addAll(branch.getSubDepartments());
        }
        return result;
    }

    static byte[] save(Collection<DepartmentComponent> nodes) throws IOException {
        Fields f = new Fields();
        f.put("count", nodes.size());
        int index = 0;
        for (DepartmentComponent node : nodes) {
            String key = index++ + ".";
            f.put(key + "id", node.getId());
            f.put(key + "name", node.getName());
            f.put(key + "branch", node instanceof Department);
            if (node instanceof Department branch) {
                List<DepartmentComponent> children = branch.getSubDepartments();
                f.put(key + "children", children.size());
                for (int j = 0; j < children.size(); j++)
                    f.put(key + "child." + j, children.get(j).getId());
            }
        }
        return f.bytes();
    }

    static Map<UUID, DepartmentComponent> load(Fields f) throws IOException {
        Map<UUID, DepartmentComponent> nodes = new LinkedHashMap<>();
        int count = f.count("count");
        // Pass 1 creates exactly one object for each department ID.
        for (int i = 0; i < count; i++) {
            UUID id = UUID.fromString(f.get(i + ".id"));
            String name = f.get(i + ".name");
            DepartmentComponent node = f.flag(i + ".branch")
                    ? new Department(id, name) : new SubDepartment(id, name);
            if (nodes.put(id, node) != null) throw new IOException("Duplicate department ID");
        }
        // Pass 2 links the same child object to any number of parents.
        int i = 0;
        for (DepartmentComponent node : nodes.values()) {
            String key = i++ + ".";
            if (!(node instanceof Department branch)) continue;
            int size = f.count(key + "children");
            for (int j = 0; j < size; j++) {
                UUID id = UUID.fromString(f.get(key + "child." + j));
                DepartmentComponent child = nodes.get(id);
                if (child == null || branch.getSubDepartments().contains(child))
                    throw new IOException("Unknown or repeated child " + id);
                branch.addSubDepartment(child);
            }
        }
        return nodes;
    }
}
