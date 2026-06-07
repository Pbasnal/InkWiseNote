package com.originb.inkwisenote2.modules.handwrittennotes.data

import java.io.Serializable

class PageTemplate : Serializable {
    var templateId: Long = 0
    var lineSpacing: Int = 0
    var lineColor: String? = null
    var lineWidth: Int = 0
}
