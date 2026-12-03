# JSON Fragment

Fragment is a reusable JSON element that can be attached to your Lychee recipes.

## Define

All fragments should be defined in the `lychee_fragment` folder in a data pack, as a JSON file. The `value` field can be any JSON element; an object is the most common case:

```json title="mymod/lychee_fragment/diamond.json"
{
    "value": {
        "type": "drop_item",
        "id": "diamond"
    }
}
```

!!! note

    Fragments can be nested. The feature can be disabled in the config (`fragment.enable`). Fragments are only processed for recipes.

## Use Fragment

### Replace the Current Element

Use `@` to replace the current element with the fragment's object:

=== "Original"

    ```json
    {
        "post": [
            {
                "@": "mymod:diamond"
            }
        ]
    }
    ```

=== "Result"

    ```json
    {
        "post": [
            {
                "type": "drop_item",
                "id": "diamond"
            }
        ]
    }
    ```

### [Spread](https://www.geeksforgeeks.org/javascript-spread-operator/) Elements to the Parent

Use `...@` inside an object to merge the fragment's members into the object containing the anchor object. Unlike `@`, which replaces an element with the fragment, `...@` only adds members, so the target object keeps everything it already had. Since the anchor must be a value of that object, put it in a throwaway key (here `_`); the anchor object itself is removed:

=== "Original"

    ```json
    {
        "type": "lychee:block_crushing",
        "landing_block": "minecraft:basalt",
        "_": {
            "...@": "mymod:common"
        },
        "post": [
            {
                "type": "drop_item",
                "id": "sugar",
                "count": 3
            }
        ]
    }
    ```

=== "`mymod/lychee_fragment/common.json`"

    ```json
    {
        "value": {
            "comment": "Shared by many recipes"
        }
    }
    ```

=== "Result"

    ```json
    {
        "type": "lychee:block_crushing",
        "landing_block": "minecraft:basalt",
        "comment": "Shared by many recipes",
        "post": [
            {
                "type": "drop_item",
                "id": "sugar",
                "count": 3
            }
        ]
    }
    ```

!!! tip

    `@` cannot give a recipe extra root fields: the anchor must be a value of some object, and `@` replaces that value. `...@` is what lets many recipes share a set of fields while each keeps its own `type`, `post`, and so on.

### Spread Elements into an Array

When the anchor object is an array element, `...@` inserts the fragment's members at that position, and the fragment's `value` must be an array. The anchor object's other keys become variables for the fragment, just like in the object form:

=== "Original"

    ```json
    {
        "post": [
            {
                "type": "drop_item",
                "id": "sugar"
            },
            {
                "...@": "mymod:gem_actions"
            },
            {
                "type": "drop_item",
                "id": "apple"
            }
        ]
    }
    ```

=== "`mymod/lychee_fragment/gem_actions.json`"

    ```json
    {
        "value": [
            {
                "type": "drop_item",
                "id": "diamond"
            },
            {
                "type": "drop_item",
                "id": "emerald"
            }
        ]
    }
    ```

=== "Result"

    ```json
    {
        "post": [
            {
                "type": "drop_item",
                "id": "sugar"
            },
            {
                "type": "drop_item",
                "id": "diamond"
            },
            {
                "type": "drop_item",
                "id": "emerald"
            },
            {
                "type": "drop_item",
                "id": "apple"
            }
        ]
    }
    ```

!!! tip

    The fragment array is flattened into the array. With `@` it would become a single element (an array inside an array) instead.

## Use Variables

You can define variables together with the fragment path, and reference them in the fragment.

=== "Recipe"

    ```json
    {
        "post": [
            {
                "@": "mymod:gems",
                "amount": 3
            }
        ]
    }
    ```

=== "`mymod/lychee_fragment/gems.json`"

    ```json
    {
        "value": {
            "type": "drop_item",
            "id": "diamond",
            "count": "$amount"
        }
    }
    ```

=== "`mymod/lychee_fragment/label.json`"

    ```json
    {
        "value": {
            "type": "custom",
            "id": "my_action",
            "data": {
                "text": "Amount: ${amount}"
            }
        }
    }
    ```

The label fragment can be used in the same way:

=== "Recipe"

    ```json
    {
        "post": [
            {
                "@": "mymod:label",
                "amount": 3
            }
        ]
    }
    ```

=== "Result"

    ```json
    {
        "post": [
            {
                "type": "custom",
                "id": "my_action",
                "data": {
                    "text": "Amount: 3"
                }
            }
        ]
    }
    ```

`$amount` is replaced with the original JSON value (here the number `3`), while `${amount}` is replaced inside a string.

!!! note

    Variable names must be unique and non-empty. The `@` or `...@` anchor cannot be used as the root element of a recipe; it must be inside an object or an array.
