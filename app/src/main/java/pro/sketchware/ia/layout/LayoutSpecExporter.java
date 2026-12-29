package pro.sketchware.ia.layout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

import pro.sketchware.beans.ViewBean;

/** Exports current Sketchware views into the JSON Spec contract used by AI layout editing. */
public final class LayoutSpecExporter {
    private final String scId;
    private final LayoutComponentRegistry registry;

    public LayoutSpecExporter(String scId, LayoutComponentRegistry registry) {
        this.scId = scId;
        this.registry = registry;
    }

    public String export(String rootClassName, Map<String, String> rootAttributes, List<ViewBean> views) {
        JSONObject document = new JSONObject();
        try {
            JSONObject rootObj = new JSONObject();
            String safeRoot = (rootClassName == null || rootClassName.trim().isEmpty())
                    ? "LinearLayout"
                    : rootClassName.trim();
            rootObj.put("type", safeRoot);

            JSONObject rootAttrsJson = new JSONObject();
            if (rootAttributes != null) {
                for (Map.Entry<String, String> entry : rootAttributes.entrySet()) {
                    String key = entry.getKey();
                    if (key == null || key.startsWith("xmlns")) continue;
                    rootAttrsJson.put(key, entry.getValue() == null ? "" : entry.getValue());
                }
            }
            rootObj.put("attributes", rootAttrsJson);
            document.put("root", rootObj);

            JSONArray viewsArray = new JSONArray();
            if (views != null) {
                for (int i = 0; i < views.size(); i++) {
                    ViewBean bean = views.get(i);
                    if (bean == null) continue;

                    JSONObject item = new JSONObject();
                    String id = (bean.id == null || bean.id.trim().isEmpty())
                            ? ("view_" + (i + 1))
                            : bean.id.trim();
                    String type = resolveViewType(bean);

                    item.put("id", id);
                    item.put("type", type);
                    item.put("parent", "root");

                    JSONObject attrs = new JSONObject();
                    if (bean.layout != null) {
                        attrs.put("android:layout_width", formatDimension(bean.layout.width));
                        attrs.put("android:layout_height", formatDimension(bean.layout.height));
                        if (bean.layout.paddingLeft > 0 || bean.layout.paddingTop > 0
                                || bean.layout.paddingRight > 0 || bean.layout.paddingBottom > 0) {
                            attrs.put("android:paddingLeft", bean.layout.paddingLeft + "dp");
                            attrs.put("android:paddingTop", bean.layout.paddingTop + "dp");
                            attrs.put("android:paddingRight", bean.layout.paddingRight + "dp");
                            attrs.put("android:paddingBottom", bean.layout.paddingBottom + "dp");
                        }
                    }
                    if (bean.text != null && bean.text.text != null && !bean.text.text.trim().isEmpty()) {
                            attrs.put("android:text", bean.text.text);
                    }
                        
                    item.put("attributes", attrs);
                    viewsArray.put(item);
                }
            }
            document.put("views", viewsArray);
        } catch (JSONException ignored) {
            return "{\"root\":{\"type\":\"LinearLayout\",\"attributes\":{}},\"views\":[]}";
        }
        return document.toString();
    }

    private String resolveViewType(ViewBean bean) {
        String name = ViewBean.getViewTypeName(bean.type);
        if (name != null && !name.trim().isEmpty() && !"unknown".equalsIgnoreCase(name)) {
            if (registry == null || registry.supports(name)) {
                return name;
            }
        }
        return "LinearLayout";
    }

    private static String formatDimension(int value) {
        if (value == -1) return "match_parent";
        if (value == -2) return "wrap_content";
        return value + "dp";
    }
}
